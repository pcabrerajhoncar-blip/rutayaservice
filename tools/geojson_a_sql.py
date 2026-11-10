#!/usr/bin/env python3
"""
RutaYa - convierte rutas dibujadas en geojson.io en un script SQL (MySQL / PostgreSQL).

IDEA: tú dibujas solo el TRAZO de cada ruta. Los paraderos se calculan solos:
  1. Los paraderos que tú pones a mano (con nombre) se respetan.
  2. Donde la ruta quede "sin paraderos" por más de --cada metros, el programa crea paraderos nuevos.
  3. Un paradero pertenece a TODA ruta que pase a menos de --desvio metros de él (no hace falta que
     coincida con un punto del trazo). Así los paraderos se comparten solos entre rutas.
  4. Los paraderos de cada ruta se ordenan por su posición a lo largo del recorrido.

USO
    python geojson_a_sql.py CARPETA_DE_RUTAS [--paraderos paraderos.geojson] [opciones]

ENTRADA
    CARPETA_DE_RUTAS   Un .geojson por ruta (o por sentido) con UNA línea (LineString).
                       Ejemplo de nombres:   L05_ida.geojson   L05_vuelta.geojson   L07.geojson
                       Si el archivo tiene Point (puntos), se toman como paraderos manuales.
    --paraderos ARCH   (opcional) un .geojson con TODOS tus paraderos propios (Point). Propiedad "nombre".

IDA Y VUELTA: cada sentido es una ruta distinta ("Línea 5 – Ida", "Línea 5 – Vuelta") y comparten paraderos.
    Dibuja los dos, o dibuja solo la ida y usa --generar-vuelta (crea la vuelta invirtiendo la ida).

OPCIONES
    -o, --salida ARCHIVO     SQL de salida (por defecto 02_datos_rutas.sql)
    --inicio-ruta N          id de la primera ruta (por defecto 100; el demo usa 8)
    --inicio-paradero N      id del primer paradero (por defecto 1000; el demo usa 10-36)
    --cada M                 separación objetivo entre paraderos generados (250 m)
    --desvio M               un paradero sirve a una ruta si queda a menos de M m del trazo (40)
    --union M                paraderos a menos de M m se consideran el mismo (30)
    --generar-vuelta         crea la vuelta de las rutas "ida" que no tengan su "vuelta"
    --circular               cierra todas las rutas como circuito (o propiedad circular=true en la línea)
    --tipo TEXTO             tipo de transporte por defecto (Combi)
    --precio X               precio por defecto (2.00)
    --frecuencia N           minutos entre combis por defecto (10)
    --velocidad M            m/min de la combi para estimar el tiempo del recorrido (300)
    --nombres-calles         pone a los paraderos el nombre de su calle (usa Nominatim por internet, ~1 s por
                             paradero; guarda un caché nombres_cache.json para no repetir)

PERSONALIZAR UNA RUTA (opcional): en geojson.io, clic en la línea > propiedades:
    nombre, tipo, precio, frecuencia, vuelta (minutos del recorrido), circular (true/false)
PERSONALIZAR UN PARADERO: propiedad "nombre" en el punto.

El SQL se ejecuta DESPUÉS de 01_crear_tablas.sql.
"""
import argparse
import glob
import json
import math
import os
import re
import sys
import time
import urllib.parse
import urllib.request

R = 6371000.0


def haversine(a, b):
    f1, f2 = math.radians(a[0]), math.radians(b[0])
    df, dl = f2 - f1, math.radians(b[1] - a[1])
    h = math.sin(df / 2) ** 2 + math.cos(f1) * math.cos(f2) * math.sin(dl / 2) ** 2
    return 2 * R * math.asin(min(1.0, math.sqrt(h)))


def lat_lng(coord):
    """GeoJSON es [lng, lat]; aquí se trabaja con (lat, lng)."""
    return (round(float(coord[1]), 6), round(float(coord[0]), 6))


def sql_texto(s):
    return "'" + str(s).replace("'", "''") + "'"


def acumulado_de(linea):
    acum = [0.0]
    for k in range(1, len(linea)):
        acum.append(acum[-1] + haversine(linea[k - 1], linea[k]))
    return acum


def proyectar(linea, acum, p):
    """(metros recorridos sobre la línea hasta el punto más cercano a p, distancia de p a la línea)."""
    mejor = (float("inf"), 0.0)
    for i in range(len(linea) - 1):
        a, b = linea[i], linea[i + 1]
        k = math.cos(math.radians(a[0]))
        ax, ay, bx, by = a[1] * k, a[0], b[1] * k, b[0]
        px, py = p[1] * k, p[0]
        dx, dy = bx - ax, by - ay
        den = dx * dx + dy * dy
        t = 0.0 if den == 0 else max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / den))
        q = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
        d = haversine(p, q)
        if d < mejor[0]:
            mejor = (d, acum[i] + haversine(a, q))
    return mejor[1], mejor[0]


def punto_en(linea, acum, m):
    """Coordenada situada a m metros del inicio de la línea."""
    m = max(0.0, min(m, acum[-1]))
    for i in range(len(linea) - 1):
        if acum[i + 1] >= m:
            seg = acum[i + 1] - acum[i]
            t = 0.0 if seg == 0 else (m - acum[i]) / seg
            a, b = linea[i], linea[i + 1]
            return (round(a[0] + (b[0] - a[0]) * t, 6), round(a[1] + (b[1] - a[1]) * t, 6))
    return linea[-1]


def titulo_nombre(base):
    """L05_ida -> 'L05 – Ida'."""
    partes = re.split(r"[_\-\s]+", base.strip())
    if len(partes) > 1 and partes[-1].lower() in ("ida", "vuelta"):
        return " ".join(partes[:-1]) + " – " + partes[-1].capitalize()
    return " ".join(partes)


def verdadero(v):
    return str(v).strip().lower() in ("1", "true", "si", "sí", "yes")


class Ruta:
    def __init__(self, nombre, linea, props):
        self.nombre = nombre
        self.props = props
        self.linea_base = linea
        self.linea = linea          # se cierra luego si es circular
        self.acum = []
        self.total = 0.0
        self.circular = False
        self.bbox = None
        self.asignados = []         # [(prog, desvio, paradero)]


def leer_archivo(ruta_archivo):
    with open(ruta_archivo, encoding="utf-8") as f:
        data = json.load(f)
    feats = data["features"] if data.get("type") == "FeatureCollection" else [data]
    lineas = [f for f in feats if (f.get("geometry") or {}).get("type") == "LineString"]
    puntos = [f for f in feats if (f.get("geometry") or {}).get("type") == "Point"]
    return lineas, puntos


def main():
    ap = argparse.ArgumentParser(description="GeoJSON de rutas -> SQL de RutaYa")
    ap.add_argument("entrada")
    ap.add_argument("--paraderos")
    ap.add_argument("-o", "--salida", default="02_datos_rutas.sql")
    ap.add_argument("--inicio-ruta", type=int, default=100)
    ap.add_argument("--inicio-paradero", type=int, default=1000)
    ap.add_argument("--cada", type=float, default=250.0)
    ap.add_argument("--desvio", type=float, default=40.0)
    ap.add_argument("--union", type=float, default=30.0)
    ap.add_argument("--generar-vuelta", action="store_true")
    ap.add_argument("--circular", action="store_true")
    ap.add_argument("--no-circular", action="store_true", help=argparse.SUPPRESS)  # compatibilidad
    ap.add_argument("--tipo", default="Combi")
    ap.add_argument("--precio", type=float, default=2.00)
    ap.add_argument("--frecuencia", type=int, default=10)
    ap.add_argument("--velocidad", type=float, default=300.0)
    ap.add_argument("--vuelta", type=int, default=None, help=argparse.SUPPRESS)  # compatibilidad
    ap.add_argument("--nombres-calles", action="store_true")
    args = ap.parse_args()

    avisos = []
    # ---------------- leer rutas y paraderos manuales ----------------
    if os.path.isdir(args.entrada):
        archivos = sorted(glob.glob(os.path.join(args.entrada, "*.geojson")) + glob.glob(os.path.join(args.entrada, "*.json")))
    else:
        archivos = [args.entrada]
    if not archivos:
        raise SystemExit("No encontré archivos .geojson en la carpeta.")

    rutas, manuales = [], []   # manuales: (punto, nombre)
    for a in archivos:
        base = os.path.splitext(os.path.basename(a))[0]
        lineas, puntos = leer_archivo(a)
        if not lineas:
            raise SystemExit(f"{base}: no tiene ninguna línea (LineString).")
        for f in lineas:
            props = f.get("properties") or {}
            nombre = str(props.get("nombre") or props.get("name") or "").strip()
            if not nombre:
                if len(lineas) > 1:
                    raise SystemExit(f"{base}: hay varias líneas; ponle la propiedad 'nombre' a cada una.")
                nombre = titulo_nombre(base)
            linea = [lat_lng(c) for c in f["geometry"]["coordinates"]]
            if len(linea) < 2:
                raise SystemExit(f"{base}: la línea necesita al menos 2 puntos.")
            rutas.append(Ruta(nombre, linea, props))
        for p in puntos:
            manuales.append((lat_lng(p["geometry"]["coordinates"]), str((p.get("properties") or {}).get("nombre") or "").strip()))
    if args.paraderos:
        _, pts = leer_archivo(args.paraderos)
        if not pts:
            raise SystemExit("El archivo de --paraderos no tiene puntos (Point).")
        for p in pts:
            manuales.append((lat_lng(p["geometry"]["coordinates"]), str((p.get("properties") or {}).get("nombre") or "").strip()))

    # vuelta automática
    if args.generar_vuelta:
        existentes = {r.nombre for r in rutas}
        for r in list(rutas):
            if r.nombre.endswith("– Ida"):
                nombre_v = r.nombre[:-len("– Ida")] + "– Vuelta"
                if nombre_v not in existentes:
                    props = dict(r.props)
                    props.pop("nombre", None)
                    props.pop("name", None)
                    rutas.append(Ruta(nombre_v, list(reversed(r.linea_base)), props))
                    existentes.add(nombre_v)
            elif not r.nombre.endswith("– Vuelta"):
                avisos.append(f"{r.nombre}: no termina en _ida / _vuelta, no se generó su vuelta.")
    nombres = [r.nombre for r in rutas]
    if len(set(nombres)) != len(nombres):
        dup = sorted({n for n in nombres if nombres.count(n) > 1})
        raise SystemExit("Hay rutas con el mismo nombre: " + ", ".join(dup))

    # ---------------- preparar rutas ----------------
    for r in rutas:
        circ = r.props.get("circular")
        r.circular = verdadero(circ) if circ not in (None, "") else (args.circular and not args.no_circular)
        linea = list(r.linea_base)
        if r.circular and haversine(linea[0], linea[-1]) > 30:
            linea.append(linea[0])
        r.linea = linea
        r.acum = acumulado_de(linea)
        r.total = r.acum[-1]
        if r.total < 100:
            raise SystemExit(f"{r.nombre}: la ruta mide solo {r.total:.0f} m; revisa el dibujo.")
        m = args.desvio / 111000.0 * 1.5
        lats = [p[0] for p in linea]
        lngs = [p[1] for p in linea]
        r.bbox = (min(lats) - m, max(lats) + m, min(lngs) - m * 1.1, max(lngs) + m * 1.1)

    # ---------------- paraderos ----------------
    paraderos = []     # dict id,nombre,lat,lng,manual,direccion
    siguiente = [args.inicio_paradero]

    def nuevo_paradero(punto, nombre, manual):
        p = {"id": siguiente[0], "nombre": nombre or f"Paradero {siguiente[0]}", "auto": not nombre,
             "lat": punto[0], "lng": punto[1], "manual": manual, "direccion": None}
        siguiente[0] += 1
        paraderos.append(p)
        return p

    # manuales: los muy juntos se fusionan
    for punto, nombre in manuales:
        cerca = next((p for p in paraderos if haversine(punto, (p["lat"], p["lng"])) <= args.union), None)
        if cerca:
            if nombre and cerca["auto"]:
                cerca["nombre"], cerca["auto"] = nombre, False
            continue
        nuevo_paradero(punto, nombre, True)

    def en_bbox(r, p):
        b = r.bbox
        return b[0] <= p["lat"] <= b[1] and b[2] <= p["lng"] <= b[3]

    def asignar(r):
        res = []
        for p in paraderos:
            if not en_bbox(r, p):
                continue
            prog, d = proyectar(r.linea, r.acum, (p["lat"], p["lng"]))
            if d <= args.desvio:
                res.append((prog, d, p))
        res.sort(key=lambda t: t[0])
        return res

    # pasada 1: rellenar huecos de cada ruta con paraderos nuevos
    for r in rutas:
        asig = asignar(r)
        progs = [t[0] for t in asig]
        if not progs or progs[0] > 40:
            nuevo_paradero(r.linea[0], None, False)
            progs.insert(0, 0.0)
        if not r.circular and (progs[-1] < r.total - 40):
            nuevo_paradero(r.linea[-1], None, False)
            progs.append(r.total)
        elif r.circular and (r.total - progs[-1]) > args.cada * 1.5:
            progs.append(r.total)       # ancla virtual: el cierre del circuito vuelve al primer paradero
        for a, b in zip(progs, progs[1:]):
            g = b - a
            k = max(0, round(g / args.cada) - 1)
            for i in range(1, k + 1):
                nuevo_paradero(punto_en(r.linea, r.acum, a + g * i / (k + 1)), None, False)

    # pasada 2: asignación final (un paradero sirve a toda ruta que pase cerca) y orden
    filas_ruta, filas_rp, filas_pt = [], [], []
    usados_global = set()
    for i, r in enumerate(rutas):
        rid = args.inicio_ruta + i
        asig = asignar(r)
        # quitar paraderos casi encimados dentro de la misma ruta (queda el manual / el más pegado al trazo)
        finales = []
        for prog, d, p in asig:
            if finales and haversine((finales[-1][2]["lat"], finales[-1][2]["lng"]), (p["lat"], p["lng"])) < args.union:
                ant = finales[-1]
                if (p["manual"], -d) > (ant[2]["manual"], -ant[1]):
                    finales[-1] = (prog, d, p)
                continue
            finales.append((prog, d, p))
        r.asignados = finales
        if len(finales) < 2:
            avisos.append(f"{r.nombre}: quedó con {len(finales)} paradero(s); revisa el dibujo.")
        try:
            vuelta = int(r.props["vuelta"]) if r.props.get("vuelta") not in (None, "") else None
        except (ValueError, TypeError):
            vuelta = None
        if vuelta is None:
            vuelta = args.vuelta or max(5, int(round(r.total / args.velocidad)))
        def num(clave, defecto, tipo):
            try:
                return tipo(r.props[clave]) if r.props.get(clave) not in (None, "") else defecto
            except (ValueError, TypeError):
                return defecto
        tipo = str(r.props.get("tipo") or args.tipo)
        precio = num("precio", args.precio, float)
        frec = num("frecuencia", args.frecuencia, int)
        filas_ruta.append((rid, r.nombre, tipo, "Ruta trazada a mano (datos de prueba).", "TRUE" if r.circular else "FALSE",
                           vuelta, frec, f"{precio:.2f}"))
        for orden, (prog, d, p) in enumerate(finales, start=1):
            filas_rp.append((rid, orden, p["id"], int(round(vuelta * prog / r.total))))
            usados_global.add(p["id"])
        for n, (la, lo) in enumerate(r.linea, start=1):
            filas_pt.append((rid, n, la, lo))

    # paraderos sin ruta (manuales lejos de todo trazo)
    for p in paraderos:
        if p["id"] not in usados_global:
            avisos.append(f"El paradero '{p['nombre']}' ({p['lat']}, {p['lng']}) no queda a menos de {args.desvio:.0f} m de ninguna ruta: se omitió.")
    paraderos = [p for p in paraderos if p["id"] in usados_global]

    # ---------------- nombres de calles (opcional) ----------------
    if args.nombres_calles:
        poner_nombres_calles(paraderos, avisos)

    # ---------------- escribir SQL ----------------
    def bloque(tabla, columnas, filas, fmt):
        out = []
        for ini in range(0, len(filas), 200):
            out.append(f"INSERT INTO {tabla} ({columnas}) VALUES")
            out.append(",\n".join("  (" + fmt(f) + ")" for f in filas[ini:ini + 200]) + ";\n")
        return "\n".join(out)

    with open(args.salida, "w", encoding="utf-8", newline="\n") as f:
        f.write("-- =====================================================================\n")
        f.write("-- RutaYa API - Paso 2: rutas, paraderos y trazados (generado con geojson_a_sql.py)\n")
        f.write(f"-- {len(rutas)} ruta(s), {len(paraderos)} paradero(s) distintos. Ejecutar DESPUÉS de 01_crear_tablas.sql.\n")
        f.write("-- Datos de prueba, no oficiales.\n")
        f.write("-- =====================================================================\n\n")
        f.write(bloque("rutas", "id, nombre, tipo_transporte, descripcion, es_circular, minutos_vuelta, frecuencia_min, precio",
                       filas_ruta, lambda t: f"{t[0]}, {sql_texto(t[1])}, {sql_texto(t[2])}, {sql_texto(t[3])}, {t[4]}, {t[5]}, {t[6]}, {t[7]}"))
        f.write("\n")
        f.write(bloque("paraderos", "id, nombre, direccion, latitud, longitud",
                       [(p["id"], p["nombre"], p["direccion"], p["lat"], p["lng"]) for p in paraderos],
                       lambda t: f"{t[0]}, {sql_texto(t[1])}, {sql_texto(t[2]) if t[2] else 'NULL'}, {t[3]}, {t[4]}"))
        f.write("\n")
        f.write(bloque("ruta_paraderos", "ruta_id, orden, paradero_id, minutos_desde_inicio", filas_rp,
                       lambda t: f"{t[0]}, {t[1]}, {t[2]}, {t[3]}"))
        f.write("\n")
        f.write(bloque("ruta_puntos", "ruta_id, orden, latitud, longitud", filas_pt,
                       lambda t: f"{t[0]}, {t[1]}, {t[2]}, {t[3]}"))

    usos = len(filas_rp)
    compartidos = sum(1 for p in paraderos if sum(1 for fr in filas_rp if fr[2] == p["id"]) > 1)
    print(f"Listo -> {args.salida}")
    print(f"  Rutas: {len(rutas)} | paraderos distintos: {len(paraderos)} | paraderos compartidos por 2+ rutas: {compartidos} "
          f"| asignaciones ruta-paradero: {usos} | puntos de trazado: {len(filas_pt)}")
    for r, fila in zip(rutas, filas_ruta):
        n = sum(1 for fr in filas_rp if fr[0] == fila[0])
        print(f"    id {fila[0]:>4}  {n:>3} paraderos  {r.total / 1000:5.1f} km  {r.nombre}")
    for a in avisos:
        print("  AVISO:", a)


def poner_nombres_calles(paraderos, avisos):
    """Nombra cada paradero con su calle usando Nominatim (necesita internet). Usa caché."""
    ruta_cache = "nombres_cache.json"
    cache = {}
    if os.path.exists(ruta_cache):
        with open(ruta_cache, encoding="utf-8") as f:
            cache = json.load(f)
    usados = {}
    for n, p in enumerate(paraderos, start=1):
        clave = f"{p['lat']:.5f},{p['lng']:.5f}"
        calle = cache.get(clave)
        if calle is None:
            calle = consultar_calle(p["lat"], p["lng"])
            cache[clave] = calle or ""
            with open(ruta_cache, "w", encoding="utf-8") as f:
                json.dump(cache, f, ensure_ascii=False)
            time.sleep(1.1)       # política de uso de Nominatim: máximo 1 consulta por segundo
        if calle and p["auto"]:
            usados[calle] = usados.get(calle, 0) + 1
            p["nombre"] = f"Paradero {calle}" + (f" ({usados[calle]})" if usados[calle] > 1 else "")
            p["direccion"] = calle
        if n % 25 == 0:
            print(f"  nombres: {n}/{len(paraderos)}")


def consultar_calle(lat, lng):
    url = "https://nominatim.openstreetmap.org/reverse?" + urllib.parse.urlencode(
        {"format": "jsonv2", "zoom": 17, "addressdetails": 1, "lat": f"{lat:.6f}", "lon": f"{lng:.6f}"})
    req = urllib.request.Request(url, headers={"User-Agent": "RutaYa-tools/1.0 (proyecto academico)", "Accept-Language": "es"})
    try:
        with urllib.request.urlopen(req, timeout=10) as r:
            a = json.load(r).get("address") or {}
        return a.get("road") or a.get("pedestrian") or a.get("residential") or ""
    except Exception:
        return ""


if __name__ == "__main__":
    sys.exit(main())
