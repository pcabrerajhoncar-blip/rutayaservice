#!/usr/bin/env python3
"""
RutaYa - convierte rutas dibujadas en Google My Maps (.kml) o geojson.io (.geojson) en un script SQL (MySQL / PostgreSQL).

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

KML (Google My Maps, recomendado): exporta "Todo el mapa" como KML y deja el .kml en la carpeta.
    Una ruta de conducción por combi con 3 puntos: A (inicio), B (donde da la vuelta) y C (regreso).
    Si el nombre no termina en _ida/_vuelta, se parte sola en Ida y Vuelta en B. Los marcadores A/B/C no son paraderos.

IDA Y VUELTA: cada sentido es una ruta distinta ("Línea 5 – Ida", "Línea 5 – Vuelta") y comparten paraderos.
    Dibuja los dos, o dibuja solo la ida y usa --generar-vuelta (crea la vuelta invirtiendo la ida).

EL SQL QUE GENERA (02_datos.sql) se puede ejecutar las veces que quieras, sin borrar cuentas:
    - borra y vuelve a crear paraderos, ruta_paraderos y ruta_puntos;
    - inserta o actualiza las rutas (id estable por nombre, guardado en ids_rutas.json junto a este script);
      al actualizar NO toca precio, horario, frecuencia ni empresa (por si los editaste en el panel);
    - borra las rutas que ya no están en tus archivos;
    - sube config.datos_version para que los teléfonos descarguen las rutas nuevas.
    COLOR de cada ruta: propiedad "color"/"stroke", o el color de la línea en My Maps, o el color de su
    nombre (Morada, Verde, Roja...), o uno de una paleta.

OPCIONES
    -o, --salida ARCHIVO     SQL de salida (por defecto 02_datos.sql)
    --mysql                  genera SQL para MySQL/MariaDB (por defecto PostgreSQL / Neon)
    --inicio-ruta N          id de la primera ruta nueva (por defecto 100)
    --inicio-paradero N      id del primer paradero (por defecto 1000)
    --hora-inicio HH:MM      primera salida del día por defecto (05:30)
    --hora-fin HH:MM         última salida del día por defecto (22:00)
    --cada M                 separación objetivo entre paraderos generados (250 m)
    --desvio M               un paradero sirve a una ruta si queda a menos de M m del trazo (40)
    --union M                paraderos a menos de M m se consideran el mismo (30)
    --generar-vuelta         crea la vuelta de las rutas "ida" que no tengan su "vuelta"
    --circular               cierra todas las rutas como circuito (o propiedad circular=true en la línea)
    --tipo TEXTO             tipo de transporte por defecto (Combi)
    --precio X               pasaje entero por defecto (1.50); el medio pasaje es la mitad (redondeada)
    --frecuencia N           minutos entre combis por defecto (10)
    --velocidad M            m/min de la combi para estimar el tiempo del recorrido (300)
    --nombres-calles         pone a los paraderos el nombre de su calle y barrio (usa Nominatim por internet,
                             ~1 s por paradero; guarda un caché nombres_cache.json junto al script).
                             Los marcadores A/B con nombre de dirección ya dan nombre al inicio y al retorno.

PERSONALIZAR UNA RUTA (opcional): en geojson.io, clic en la línea > propiedades:
    nombre, tipo, precio, frecuencia, vuelta (minutos del recorrido), circular (true/false), color (#RRGGBB)
PERSONALIZAR UN PARADERO: propiedad "nombre" en el punto.

El SQL se ejecuta DESPUÉS de 01_tablas.sql.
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


def _etq(e):
    return e.tag.rsplit("}", 1)[-1]


_PLUS_CODE = re.compile(r"^[23456789CFGHJMPQRVWX]{4,8}\+[23456789CFGHJMPQRVWX]{2,3}\b", re.I)


def nombre_de_marcador(texto):
    """'Av. Chinchaysuyo Mz.55 - Lt.5, Chiclayo 14008, Perú' -> 'Av. Chinchaysuyo Mz.55 - Lt.5'.
    Devuelve '' si el nombre no sirve (vacío, 'A'/'B', o un código de Google como '54X5+HW')."""
    t = (texto or "").strip()
    if not t or _PLUS_CODE.match(t):
        return ""
    t = t.split(",")[0].strip()
    return t if len(t) > 2 else ""


CONFIG = {}   # nombre de capa -> ajustes (ver config_rutas.json)


def cargar_config(ruta):
    global CONFIG
    try:
        with open(ruta, encoding="utf-8") as f:
            CONFIG = {str(k).strip(): v for k, v in (json.load(f).get("rutas") or {}).items()}
    except (OSError, ValueError):
        CONFIG = {}


def cfg_de(nombre):
    return CONFIG.get(str(nombre).strip(), {})


def props_de_cfg(cfg):
    pr = {}
    for k in ("precio", "frecuencia", "tipo"):
        if cfg.get(k) not in (None, ""):
            pr[k] = cfg[k]
    if cfg.get("directo"):
        pr["modalidad"] = "LLENA_Y_SALE"
    return pr


def leer_kml(ruta_archivo, base, avisos):
    """Lee un .kml exportado de Google My Maps. Devuelve (lineas, puntos) como features tipo GeoJSON.

    - Cada capa con una ruta de conducción trae 1 línea + marcadores (A, B, C...). Esos marcadores NO son
      paraderos: se usan solo para saber dónde da la vuelta la combi.
    - Línea cerrada (empieza y termina en el mismo sitio) con 3+ marcadores y sin _ida/_vuelta en el nombre:
      se parte en Ida y Vuelta en el marcador más lejano del inicio.
    - Marcadores sueltos (capa sin línea) = paraderos manuales, con el nombre del marcador.
    - Nombre: si el archivo tiene una sola ruta, el del archivo; si tiene varias, el de cada línea/capa.
    """
    import xml.etree.ElementTree as ET
    raiz = ET.parse(ruta_archivo).getroot()

    def coords_de(elem):
        for x in elem.iter():
            if _etq(x) == "coordinates":
                return [[float(v) for v in t.split(",")[:2]] for t in (x.text or "").split()]
        return []

    contenedores = []

    def buscar(e):
        if any(_etq(c) == "Placemark" for c in e):
            contenedores.append(e)
        for c in e:
            if _etq(c) in ("Document", "Folder"):
                buscar(c)

    buscar(raiz)
    rutas_kml, puntos = [], []
    for cont in contenedores:
        lins, pts = [], []
        for pm in cont:
            if _etq(pm) != "Placemark":
                continue
            nom = next(((c.text or "").strip() for c in pm if _etq(c) == "name"), "")
            estilo = next(((c.text or "").strip() for c in pm if _etq(c) == "styleUrl"), "")
            if any(_etq(x) == "LineString" for x in pm.iter()):
                m = re.search(r"line-([0-9A-Fa-f]{6})", estilo)
                # 1267FF es el azul que My Maps pone por defecto: se trata como "sin color elegido"
                color = "#" + m.group(1).upper() if m and m.group(1).upper() != "1267FF" else None
                lins.append((nom, coords_de(pm), color))
            elif any(_etq(x) == "Point" for x in pm.iter()):
                c = coords_de(pm)
                if c:
                    pts.append((nom, c[0]))
        if lins:
            for nom, c, color in lins:
                rutas_kml.append((nom, c, color, [p for _, p in pts], pts))
        else:
            puntos.extend(pts)

    unico = len(rutas_kml) == 1
    salida = []
    for nom, c, color, marc, marc_nom in rutas_kml:
        b = base if unico else (nom or base)
        cfg = cfg_de(b)
        if cfg.get("excluir"):
            avisos.append(f"{b}: excluida por config_rutas.json ({cfg.get('motivo', 'sin motivo')}).")
            continue
        extra = props_de_cfg(cfg)
        if cfg.get("nombre"):
            b = str(cfg["nombre"]).strip()
        if cfg.get("color") and not color:
            color = str(cfg["color"])
        if cfg.get("directo"):
            # "sale cuando se llena": solo se dibuja la ida; la vuelta se genera invirtiendo el trazo
            if haversine(lat_lng(c[0]), lat_lng(c[-1])) < 200:
                avisos.append(f"{b}: marcada como directa pero el trazo es cerrado; dibuja solo la ida (A -> B).")
            if len(marc_nom) >= 2:
                for n_m, p_m in (marc_nom[0], marc_nom[-1]):
                    limpio = nombre_de_marcador(n_m)
                    if limpio:
                        puntos.append((limpio, p_m))
            salida.append((titulo_nombre(b + "_ida"), c, color, extra))
            salida.append((titulo_nombre(b + "_vuelta"), list(reversed(c)), color, extra))
            continue
        if re.split(r"[_\-\s]+", b.strip())[-1].lower() in ("ida", "vuelta"):
            salida.append((titulo_nombre(b), c, color, extra))
            continue
        cerrada = haversine(lat_lng(c[0]), lat_lng(c[-1])) < 200
        if len(marc) >= 3 and cerrada:
            lejos = max(marc, key=lambda p: haversine(lat_lng(marc[0]), lat_lng(p)))
            k = min(range(len(c)), key=lambda i: haversine(lat_lng(c[i]), lat_lng(lejos)))
            if 2 <= k <= len(c) - 3:
                # el inicio (A) y el punto de retorno (B) son terminales reales: si el marcador tiene un nombre
                # útil (una dirección), ese paradero se llamará así en vez de "Paradero 1063"
                terminales = [marc_nom[0]] + [t for t in marc_nom if t[1] == lejos][:1]
                for n_m, p_m in terminales:
                    limpio = nombre_de_marcador(n_m)
                    if limpio:
                        puntos.append((limpio, p_m))
                salida.append((titulo_nombre(b + "_ida"), c[:k + 1], color, extra))
                salida.append((titulo_nombre(b + "_vuelta"), c[k:], color, extra))
                continue
        if len(marc) >= 3 and not cerrada:
            avisos.append(f"{b}: tiene 3+ marcadores pero no termina donde empieza; no la partí en ida y vuelta.")
        salida.append((titulo_nombre(b), c, color, extra))

    lineas = [{"properties": {**ex, "nombre": n, "color": col}, "geometry": {"type": "LineString", "coordinates": c}}
              for n, c, col, ex in salida]
    pts_f = [{"properties": {"nombre": n}, "geometry": {"type": "Point", "coordinates": p}} for n, p in puntos]
    return lineas, pts_f


PALETA = ["#7C3AED", "#16A34A", "#DC2626", "#2563EB", "#EA580C", "#DB2777",
          "#0891B2", "#CA8A04", "#4F46E5", "#059669", "#9333EA", "#B45309"]

# palabra en el nombre de la línea -> color (sin tildes, en minúsculas)
COLORES_NOMBRE = [("morad", "#7C3AED"), ("violet", "#7C3AED"), ("verde", "#16A34A"), ("roj", "#DC2626"),
                  ("azul", "#2563EB"), ("amarill", "#CA8A04"), ("naranj", "#EA580C"), ("rosad", "#DB2777"),
                  ("celest", "#0891B2"), ("turques", "#0D9488"), ("marron", "#92400E"), ("negr", "#1F2937"),
                  ("gris", "#6B7280"), ("blanc", "#94A3B8"), ("dorad", "#B45309"), ("guind", "#881337")]


def nombre_base(nombre):
    """'Línea 5 – Ida' -> 'Línea 5' (la ida y la vuelta comparten color)."""
    for suf in (" – Ida", " – Vuelta"):
        if nombre.endswith(suf):
            return nombre[: -len(suf)]
    return nombre


def color_de_ruta(nombre, props):
    c = str(props.get("color") or props.get("stroke") or "").strip()
    if re.fullmatch(r"#?[0-9A-Fa-f]{6}", c):
        return "#" + c.lstrip("#").upper()
    import unicodedata
    plano = "".join(ch for ch in unicodedata.normalize("NFD", nombre_base(nombre).lower())
                    if unicodedata.category(ch) != "Mn")
    for palabra, col in COLORES_NOMBRE:
        if palabra in plano:
            return col
    import zlib
    return PALETA[zlib.crc32(nombre_base(nombre).encode("utf-8")) % len(PALETA)]


def hora_sql(texto, defecto):
    m = re.fullmatch(r"(\d{1,2}):(\d{2})", str(texto or "").strip())
    if not m or int(m.group(1)) > 23 or int(m.group(2)) > 59:
        m = re.fullmatch(r"(\d{1,2}):(\d{2})", defecto)
    return f"'{int(m.group(1)):02d}:{m.group(2)}:00'"


def cargar_ids(ruta):
    try:
        with open(ruta, encoding="utf-8") as f:
            return {str(k): int(v) for k, v in json.load(f).items()}
    except (OSError, ValueError):
        return {}


def main():
    ap = argparse.ArgumentParser(description="GeoJSON de rutas -> SQL de RutaYa")
    ap.add_argument("entrada")
    ap.add_argument("--paraderos")
    ap.add_argument("-o", "--salida", default="02_datos.sql")
    ap.add_argument("--inicio-ruta", type=int, default=100)
    ap.add_argument("--inicio-paradero", type=int, default=1000)
    ap.add_argument("--cada", type=float, default=300.0)
    ap.add_argument("--osm", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "osm_cache"),
                    help="carpeta con las calles de OpenStreetMap (la llena osm_calles.py); si no existe, se usa el reparto simple")
    ap.add_argument("--desvio", type=float, default=40.0)
    ap.add_argument("--union", type=float, default=30.0)
    ap.add_argument("--generar-vuelta", action="store_true")
    ap.add_argument("--circular", action="store_true")
    ap.add_argument("--no-circular", action="store_true", help=argparse.SUPPRESS)  # compatibilidad
    ap.add_argument("--tipo", default="Combi")
    ap.add_argument("--precio", type=float, default=1.50)
    ap.add_argument("--hora-inicio", default="05:30")
    ap.add_argument("--hora-fin", default="22:00")
    ap.add_argument("--mysql", action="store_true")
    ap.add_argument("--ids", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "ids_rutas.json"),
                    help=argparse.SUPPRESS)
    ap.add_argument("--frecuencia", type=int, default=10)
    ap.add_argument("--velocidad", type=float, default=300.0)
    ap.add_argument("--vuelta", type=int, default=None, help=argparse.SUPPRESS)  # compatibilidad
    ap.add_argument("--nombres-calles", action="store_true")
    ap.add_argument("--config", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "config_rutas.json"),
                    help="archivo con precio, nombre, directo y exclusiones por ruta (config_rutas.json)")
    args = ap.parse_args()
    cargar_config(args.config)

    avisos = []
    # ---------------- leer rutas y paraderos manuales ----------------
    if os.path.isdir(args.entrada):
        archivos = sorted(glob.glob(os.path.join(args.entrada, "*.geojson")) + glob.glob(os.path.join(args.entrada, "*.json"))
                          + glob.glob(os.path.join(args.entrada, "*.kml")))
        for kmz in glob.glob(os.path.join(args.entrada, "*.kmz")):
            avisos.append(f"{os.path.basename(kmz)}: no leo .kmz; expórtalo como KML (casilla 'Exportar como KML').")
    else:
        archivos = [args.entrada]
    if not archivos:
        raise SystemExit("No encontré archivos .geojson ni .kml en la carpeta.")

    rutas, manuales = [], []   # manuales: (punto, nombre)
    for a in archivos:
        base = os.path.splitext(os.path.basename(a))[0]
        if a.lower().endswith(".kml"):
            lineas, puntos = leer_kml(a, base, avisos)
        else:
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

    red = None
    if args.osm and os.path.isdir(args.osm):
        try:
            from paraderos_osm import Red
            red = Red(args.osm)
            if red.vacia():
                red = None
        except ImportError:
            red = None
    print("  calles de OpenStreetMap:", f"{len(red.ways)} calles, {len(red.cruces)} esquinas" if red else "no disponibles (reparto simple)")

    def nuevo_paradero(punto, nombre, manual, ruta=None, prog=None):
        p = {"id": siguiente[0], "nombre": nombre or f"Paradero {siguiente[0]}", "auto": not nombre,
             "lat": punto[0], "lng": punto[1], "manual": manual, "direccion": None,
             "ref": (ruta, prog) if ruta is not None else None}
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
        r.cruces = red.cruces_de_ruta(r.linea, r.acum) if red else None
        osm_ok = bool(red) and all(red.cubre(*r.linea[k]) for k in (0, len(r.linea) // 2, len(r.linea) - 1))
        if red and not osm_ok:
            avisos.append(f"{r.nombre}: faltan calles de OpenStreetMap en esta zona; se usa el reparto simple.")
        asig = asignar(r)
        progs = [t[0] for t in asig]
        if not progs or progs[0] > 40:
            p0 = red.ajustar_extremo(r.cruces, 0.0, r.total, True) if osm_ok else 0.0
            nuevo_paradero(punto_en(r.linea, r.acum, p0) if osm_ok else r.linea[0], None, False, r, p0)
            progs.insert(0, p0)
        if not r.circular and (progs[-1] < r.total - 40):
            pe = red.ajustar_extremo(r.cruces, r.total, r.total, False) if osm_ok else r.total
            nuevo_paradero(punto_en(r.linea, r.acum, pe) if osm_ok else r.linea[-1], None, False, r, pe)
            progs.append(pe)
        elif r.circular and (r.total - progs[-1]) > args.cada * 1.5:
            progs.append(r.total)       # ancla virtual: el cierre del circuito vuelve al primer paradero
        for a, b in zip(progs, progs[1:]):
            if osm_ok:
                for pr in red.colocar(r.cruces, a, b, args.cada):
                    nuevo_paradero(punto_en(r.linea, r.acum, pr), None, False, r, pr)
            else:
                g = b - a
                k = max(0, round(g / args.cada) - 1)
                for i in range(1, k + 1):
                    nuevo_paradero(punto_en(r.linea, r.acum, a + g * i / (k + 1)), None, False)

    # pasada 2: asignación final (un paradero sirve a toda ruta que pase cerca) y orden
    filas_ruta, filas_rp, filas_pt = [], [], []
    usados_global = set()
    # ids estables: la misma ruta (mismo nombre) conserva su id entre cargas -> no se pierden favoritos
    ids = cargar_ids(args.ids)
    siguiente = max([args.inicio_ruta - 1] + list(ids.values())) + 1
    for r in rutas:
        if r.nombre not in ids:
            ids[r.nombre] = siguiente
            siguiente += 1
    for r in rutas:
        rid = ids[r.nombre]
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
        medio = math.ceil(precio / 2 * 10 - 1e-9) / 10
        frec = num("frecuencia", args.frecuencia, int)
        modalidad = "LLENA_Y_SALE" if str(r.props.get("modalidad") or "").upper() == "LLENA_Y_SALE" else "NORMAL"
        filas_ruta.append((rid, r.nombre, tipo, "Ruta trazada a mano (datos de prueba).", "TRUE" if r.circular else "FALSE",
                           vuelta, frec, f"{precio:.2f}", f"{medio:.2f}",
                           hora_sql(r.props.get("hora_inicio"), args.hora_inicio),
                           hora_sql(r.props.get("hora_fin"), args.hora_fin),
                           color_de_ruta(r.nombre, r.props), modalidad,
                           r.props.get("precio") not in (None, "")))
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

    # ---------------- nombres de calles ----------------
    if red:
        for p in paraderos:
            if not p["auto"] or not p.get("ref"):
                continue
            r, prog = p["ref"]
            a0, a1 = max(0.0, prog - 15), min(r.total, prog + 15)
            (la0, lo0), (la1, lo1) = punto_en(r.linea, r.acum, a0), punto_en(r.linea, r.acum, a1)
            rumbo = math.degrees(math.atan2((lo1 - lo0) * math.cos(math.radians(la0)), la1 - la0))
            nombre, _, _ = red.nombre_en(p["lat"], p["lng"], rumbo, r.cruces, prog)
            if nombre:
                p["nombre"], p["auto"] = nombre, False
    if args.nombres_calles:
        poner_nombres_calles(paraderos, avisos)

    # ---------------- escribir SQL ----------------
    def bloque(tabla, columnas, filas, fmt):
        out = []
        for ini in range(0, len(filas), 200):
            out.append(f"INSERT INTO {tabla} ({columnas}) VALUES")
            out.append(",\n".join("  (" + fmt(f) + ")" for f in filas[ini:ini + 200]) + ";\n")
        return "\n".join(out)

    version = time.strftime("%Y%m%d%H%M%S")
    cols_ruta = ("id, nombre, tipo_transporte, descripcion, es_circular, minutos_vuelta, frecuencia_min, "
                 "precio, precio_medio, hora_inicio, hora_fin, color, modalidad")
    # al actualizar una ruta que ya existe solo cambia lo que viene del dibujo (precio, horario, etc. se respetan)
    if args.mysql:
        upsert = ("ON DUPLICATE KEY UPDATE nombre = VALUES(nombre), es_circular = VALUES(es_circular), "
                  "minutos_vuelta = VALUES(minutos_vuelta), color = VALUES(color), modalidad = VALUES(modalidad)")
    else:
        upsert = ("ON CONFLICT (id) DO UPDATE SET nombre = EXCLUDED.nombre, es_circular = EXCLUDED.es_circular, "
                  "minutos_vuelta = EXCLUDED.minutos_vuelta, color = EXCLUDED.color, modalidad = EXCLUDED.modalidad")
    filas_txt = ",\n".join(
        f"  ({t[0]}, {sql_texto(t[1])}, {sql_texto(t[2])}, {sql_texto(t[3])}, {t[4]}, {t[5]}, {t[6]}, "
        f"{t[7]}, {t[8]}, {t[9]}, {t[10]}, {sql_texto(t[11])}, {sql_texto(t[12])})" for t in filas_ruta)
    # precio escrito en config_rutas.json (o en las propiedades de la línea): se aplica también a rutas ya existentes
    precios_sql = "".join(f"UPDATE rutas SET precio = {t[7]}, precio_medio = {t[8]}, frecuencia_min = {t[6]} WHERE id = {t[0]};\n"
                          for t in filas_ruta if t[13])
    ids_actuales = ", ".join(str(t[0]) for t in filas_ruta)

    with open(args.salida, "w", encoding="utf-8", newline="\n") as f:
        f.write("-- =====================================================================\n")
        f.write("-- RutaYa API - 02_datos.sql: rutas, paraderos y trazados (generado con geojson_a_sql.py)\n")
        f.write(f"-- {len(rutas)} ruta(s), {len(paraderos)} paradero(s) distintos.\n")
        f.write("-- Se puede ejecutar varias veces: reemplaza las rutas SIN borrar cuentas, viajes ni favoritos.\n")
        f.write(f"-- Para {'MySQL / MariaDB' if args.mysql else 'PostgreSQL (Neon)'}. Datos de prueba, no oficiales.\n")
        f.write("-- =====================================================================\n\n")
        f.write("START TRANSACTION;\n\n" if args.mysql else "BEGIN;\n\n")
        f.write("-- 1. Se borran paraderos y trazados (se vuelven a crear abajo)\n")
        f.write("DELETE FROM ruta_puntos;\nDELETE FROM ruta_paraderos;\nDELETE FROM paraderos;\n\n")
        f.write("-- 2. Rutas: se insertan las nuevas y se actualizan las que ya existían\n")
        f.write(f"INSERT INTO rutas ({cols_ruta}) VALUES\n{filas_txt}\n{upsert};\n\n")
        if precios_sql:
            f.write("-- 2b. Precios definidos en config_rutas.json\n" + precios_sql + "\n")
        f.write("-- 3. Rutas que ya no están en tus archivos\n")
        f.write(f"DELETE FROM rutas WHERE id NOT IN ({ids_actuales});\n\n")
        f.write("-- 4. Paraderos, paraderos de cada ruta y trazados\n")
        f.write(bloque("paraderos", "id, nombre, direccion, latitud, longitud",
                       [(p["id"], p["nombre"], p["direccion"], p["lat"], p["lng"]) for p in paraderos],
                       lambda t: f"{t[0]}, {sql_texto(t[1])}, {sql_texto(t[2]) if t[2] else 'NULL'}, {t[3]}, {t[4]}"))
        f.write("\n")
        f.write(bloque("ruta_paraderos", "ruta_id, orden, paradero_id, minutos_desde_inicio", filas_rp,
                       lambda t: f"{t[0]}, {t[1]}, {t[2]}, {t[3]}"))
        f.write("\n")
        f.write(bloque("ruta_puntos", "ruta_id, orden, latitud, longitud", filas_pt,
                       lambda t: f"{t[0]}, {t[1]}, {t[2]}, {t[3]}"))
        f.write("\n-- 5. Nueva versión de los datos: los teléfonos descargarán las rutas actualizadas\n")
        f.write(f"UPDATE config SET valor = '{version}', actualizado = CURRENT_TIMESTAMP WHERE clave = 'datos_version';\n\n")
        f.write("COMMIT;\n")

    # se guardan los ids solo de rutas existentes (las borradas dejan de reservar su id)
    try:
        with open(args.ids, "w", encoding="utf-8") as f:
            json.dump({r.nombre: ids[r.nombre] for r in rutas}, f, ensure_ascii=False, indent=1)
    except OSError as e:
        avisos.append(f"No pude guardar {args.ids}: {e}")

    usos = len(filas_rp)
    compartidos = sum(1 for p in paraderos if sum(1 for fr in filas_rp if fr[2] == p["id"]) > 1)
    print(f"Listo -> {args.salida}")
    print(f"  Rutas: {len(rutas)} | paraderos distintos: {len(paraderos)} | paraderos compartidos por 2+ rutas: {compartidos} "
          f"| asignaciones ruta-paradero: {usos} | puntos de trazado: {len(filas_pt)}")
    for r, fila in zip(rutas, filas_ruta):
        n = sum(1 for fr in filas_rp if fr[0] == fila[0])
        print(f"    id {fila[0]:>4}  {n:>3} paraderos  {r.total / 1000:5.1f} km  {fila[11]}  {fila[12]:<12} S/ {fila[7]}  {r.nombre}")
    print(f"  versión de datos: {version}")
    for a in avisos:
        print("  AVISO:", a)


def poner_nombres_calles(paraderos, avisos):
    """Nombra cada paradero automático con su calle usando Nominatim (necesita internet). Usa caché.
    Nombre = calle (ej. 'Av. Mariano Cornejo'); dirección = barrio/urbanización. Los que tú nombraste no se tocan."""
    ruta_cache = os.path.join(os.path.dirname(os.path.abspath(__file__)), "nombres_cache.json")
    cache = {}
    if os.path.exists(ruta_cache):
        with open(ruta_cache, encoding="utf-8") as f:
            cache = json.load(f)
    pendientes = [p for p in paraderos if p["auto"]]
    limite = time.time() + float(os.environ.get("TIEMPO", "1e9"))   # segundos disponibles en esta tanda
    for n, p in enumerate(pendientes, start=1):
        if time.time() > limite:
            avisos.append("Se acabó el tiempo de esta tanda: vuelve a ejecutar el mismo comando para seguir con los nombres (queda guardado).")
            break
        clave = f"{p['lat']:.5f},{p['lng']:.5f}"
        dato = cache.get(clave)
        if isinstance(dato, str):          # caché de la versión anterior
            dato = {"calle": dato, "zona": ""}
        if dato is None:
            dato = consultar_calle(p["lat"], p["lng"])
            if dato is None:               # sin internet / error: no se guarda para reintentar la próxima vez
                avisos.append("No pude consultar Nominatim (¿sin internet?): los paraderos quedan con nombre numérico.")
                break
            cache[clave] = dato
            with open(ruta_cache, "w", encoding="utf-8") as f:
                json.dump(cache, f, ensure_ascii=False)
            time.sleep(1.1)       # política de uso de Nominatim: máximo 1 consulta por segundo
        if dato.get("calle"):
            p["nombre"] = dato["calle"]
            p["direccion"] = dato.get("zona") or None
        if n % 25 == 0:
            print(f"  nombres: {n}/{len(pendientes)}")


def consultar_calle(lat, lng):
    """Devuelve {'calle':..., 'zona':...}; None si falló la consulta."""
    url = "https://nominatim.openstreetmap.org/reverse?" + urllib.parse.urlencode(
        {"format": "jsonv2", "zoom": 17, "addressdetails": 1, "lat": f"{lat:.6f}", "lon": f"{lng:.6f}"})
    req = urllib.request.Request(url, headers={"User-Agent": "RutaYa-tools/1.0 (proyecto academico)", "Accept-Language": "es"})
    try:
        with urllib.request.urlopen(req, timeout=10) as r:
            a = json.load(r).get("address") or {}
    except Exception:
        return None
    calle = a.get("road") or a.get("pedestrian") or a.get("residential") or ""
    zona = a.get("neighbourhood") or a.get("suburb") or a.get("quarter") or a.get("city_district") or ""
    return {"calle": calle, "zona": zona}


if __name__ == "__main__":
    sys.exit(main())
