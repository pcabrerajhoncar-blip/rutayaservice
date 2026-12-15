#!/usr/bin/env python3
"""Paraderos "bien puestos" usando las calles reales de OpenStreetMap (archivos de tools/osm_cache/).

Reglas (así se ponen los paraderos de verdad):
  1. Nunca dentro de un cruce: a más de LIBRE metros de cualquier esquina.
  2. De preferencia justo DESPUES de cruzar una esquina (DESPUES metros), que es donde para la combi.
  3. Separados unos CADA metros (300 m por defecto).
  4. Con nombre real de la calle y de la calle que cruza ("Av. José Balta con Calle Lima").

Uso suelto para medir un SQL ya generado:   python paraderos_osm.py --medir 02_datos.sql
"""
import glob
import json
import math
import os
import re
import sys

AQUI = os.path.dirname(os.path.abspath(__file__))
LAT0, LNG0 = -6.77, -79.84
K_LAT = 110574.0
K_LNG = 111320.0 * math.cos(math.radians(LAT0))
CELDA_GRADOS = 0.02          # tamaño de cada archivo de osm_cache
GRID = 60.0                  # metros, para el índice espacial

LIBRE = 28.0                 # un paradero debe quedar al menos a esto de una esquina
DESPUES = 25.0               # distancia ideal después de la esquina
RADIO_CRUCE_RUTA = 22.0      # una esquina "toca" la ruta si queda a menos de esto del trazo


def xy(lat, lng):
    return ((lng - LNG0) * K_LNG, (lat - LAT0) * K_LAT)


def latlng(x, y):
    return (y / K_LAT + LAT0, x / K_LNG + LNG0)


def _dist_seg(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    l2 = dx * dx + dy * dy
    t = 0.0 if l2 == 0 else max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / l2))
    qx, qy = ax + t * dx, ay + t * dy
    return math.hypot(px - qx, py - qy), t


def nombre_corto(n):
    if not n:
        return None
    n = n.strip()
    for largo, corto in (("Avenida ", "Av. "), ("Calle ", "Calle "), ("Carretera ", "Carretera "), ("Jirón ", "Jr. "), ("Pasaje ", "Psje. ")):
        if n.startswith(largo):
            return corto + n[len(largo):]
    return n


class Red:
    """Calles y esquinas de OpenStreetMap."""

    def __init__(self, carpeta):
        self.celdas = set()
        self.ways = []                 # (nombre, tipo, [(x,y),...])
        self.segs_grid = {}            # celda -> [(way_i, ax,ay,bx,by)]
        self.cruces = []               # (x, y, {nombres})
        self.cruces_grid = {}
        self.paradas = []              # (x, y, nombre) paraderos reales de OSM
        vistos = set()
        grados = {}
        nombres_en = {}
        for f in sorted(glob.glob(os.path.join(carpeta, "*.json"))):
            m = re.match(r"(-?\d+)_(-?\d+)\.json$", os.path.basename(f))
            if not m:
                continue
            self.celdas.add((int(m.group(1)), int(m.group(2))))
            try:
                datos = json.load(open(f, encoding="utf-8"))
            except (OSError, ValueError):
                continue
            for e in datos.get("elements", []):
                clave = (e["type"], e["id"]) if "id" in e else None
                if clave in vistos:
                    continue
                vistos.add(clave)
                if e["type"] == "node":
                    t = e.get("tags", {})
                    self.paradas.append((*xy(e["lat"], e["lon"]), t.get("name")))
                    continue
                geom = e.get("geometry") or []
                if len(geom) < 2:
                    continue
                tags = e.get("tags", {})
                pts = [xy(g["lat"], g["lon"]) for g in geom]
                wi = len(self.ways)
                nombre = nombre_corto(tags.get("name"))
                self.ways.append((nombre, tags.get("highway"), pts))
                for k, g in enumerate(geom):
                    key = (round(g["lat"], 7), round(g["lon"], 7))
                    grados[key] = grados.get(key, 0) + (1 if k > 0 else 0) + (1 if k < len(geom) - 1 else 0)
                    if nombre:
                        nombres_en.setdefault(key, set()).add(nombre)
                for (ax, ay), (bx, by) in zip(pts, pts[1:]):
                    for c in self._celdas_de(ax, ay, bx, by):
                        self.segs_grid.setdefault(c, []).append((wi, ax, ay, bx, by))
        for (la, lo), g in grados.items():
            if g >= 3:
                x, y = xy(la, lo)
                self.cruces.append((x, y, nombres_en.get((la, lo), set())))
                self.cruces_grid.setdefault((int(x // GRID), int(y // GRID)), []).append(len(self.cruces) - 1)

    @staticmethod
    def _celdas_de(ax, ay, bx, by):
        c0x, c1x = sorted((int(ax // GRID), int(bx // GRID)))
        c0y, c1y = sorted((int(ay // GRID), int(by // GRID)))
        return [(cx, cy) for cx in range(c0x, c1x + 1) for cy in range(c0y, c1y + 1)]

    def vacia(self):
        return not self.ways

    def cubre(self, lat, lng):
        return (math.floor(lat / CELDA_GRADOS), math.floor(lng / CELDA_GRADOS)) in self.celdas

    def cruces_cerca(self, x, y, r):
        res = []
        n = int(r // GRID) + 1
        cx, cy = int(x // GRID), int(y // GRID)
        for i in range(cx - n, cx + n + 1):
            for j in range(cy - n, cy + n + 1):
                for k in self.cruces_grid.get((i, j), ()):
                    c = self.cruces[k]
                    if math.hypot(c[0] - x, c[1] - y) <= r:
                        res.append(c)
        return res

    def distancia_a_cruce(self, lat, lng):
        x, y = xy(lat, lng)
        cs = self.cruces_cerca(x, y, 60.0)
        return min((math.hypot(c[0] - x, c[1] - y) for c in cs), default=999.0)

    # ------------------------------------------------------------------ cruces a lo largo de una ruta
    def cruces_de_ruta(self, linea, acum):
        """[(progreso_m, {nombres})] de las esquinas que toca la ruta, ordenadas y sin repetidos (<12 m)."""
        pts = [xy(la, lo) for la, lo in linea]
        hallados = {}
        for i in range(len(pts) - 1):
            (ax, ay), (bx, by) = pts[i], pts[i + 1]
            largo = math.hypot(bx - ax, by - ay)
            for (cx, cy, nombres) in self.cruces_cerca((ax + bx) / 2, (ay + by) / 2, largo / 2 + RADIO_CRUCE_RUTA):
                d, t = _dist_seg(cx, cy, ax, ay, bx, by)
                if d <= RADIO_CRUCE_RUTA:
                    prog = acum[i] + t * largo
                    hallados[(round(cx, 1), round(cy, 1))] = (prog, nombres)
        lista = sorted(hallados.values(), key=lambda t: t[0])
        res = []
        for prog, nombres in lista:
            if res and prog - res[-1][0] < 12.0:
                res[-1] = (res[-1][0], res[-1][1] | nombres)
            else:
                res.append((prog, set(nombres)))
        return res

    # ------------------------------------------------------------------ colocar paraderos en un hueco
    @staticmethod
    def libres_de_cruce(progs_cruces, prog):
        return all(abs(prog - s) >= LIBRE for s in progs_cruces)

    def colocar(self, cruces, a, b, cada):
        """Progresos (m) donde poner paraderos entre a y b (sin incluirlos). cruces = cruces_de_ruta."""
        sc = [c[0] for c in cruces]
        cand = []
        pos = a + 30.0
        while pos <= b - 30.0:
            if self.libres_de_cruce(sc, pos):
                tras = any(0 <= pos - s <= DESPUES + 12.0 and abs(pos - s - DESPUES) <= 12.0 for s in sc)
                cand.append((pos, tras))
            pos += 5.0
        res = []
        ult = a
        while b - ult > cada * 1.35:
            objetivo = ult + cada
            for lo_f, hi_f in ((0.6, 1.4), (0.3, 2.0)):
                ventana = [(p, t) for p, t in cand if ult + cada * lo_f <= p <= min(ult + cada * hi_f, b - 90.0)]
                if ventana:
                    break
            if not ventana:
                break
            p, _ = min(ventana, key=lambda pt: abs(pt[0] - objetivo) - (35.0 if pt[1] else 0.0))
            res.append(p)
            ult = p
        return res

    def ajustar_extremo(self, cruces, prog, total, es_inicio):
        """Si la terminal cae en una esquina, la corre al tramo recto más cercano (máx. 60 m hacia adentro)."""
        sc = [c[0] for c in cruces]
        if self.libres_de_cruce(sc, prog):
            return prog
        paso = 5.0 if es_inicio else -5.0
        p = prog
        for _ in range(12):
            p += paso
            if 0 < p < total and self.libres_de_cruce(sc, p):
                return p
        return prog

    # ------------------------------------------------------------------ nombres
    def nombre_en(self, lat, lng, rumbo_grados=None, cruces_ruta=None, prog=None):
        """('Av. José Balta con Calle Lima' | 'Av. José Balta' | None, calle_principal, calle_que_cruza)."""
        x, y = xy(lat, lng)
        mejor, mejor_pun = None, 1e9
        for i in range(int(x // GRID) - 1, int(x // GRID) + 2):
            for j in range(int(y // GRID) - 1, int(y // GRID) + 2):
                for (wi, ax, ay, bx, by) in self.segs_grid.get((i, j), ()):
                    nombre = self.ways[wi][0]
                    if not nombre:
                        continue
                    d, _ = _dist_seg(x, y, ax, ay, bx, by)
                    if d > 32.0:
                        continue
                    pen = 0.0
                    if rumbo_grados is not None:
                        ang = math.degrees(math.atan2(bx - ax, by - ay)) % 180.0
                        dif = abs(((ang - rumbo_grados % 180.0) + 90.0) % 180.0 - 90.0)
                        pen = dif * 0.5
                    if d + pen < mejor_pun:
                        mejor, mejor_pun = nombre, d + pen
        if not mejor:
            return None, None, None
        cruza = None
        if cruces_ruta is not None and prog is not None:
            cerca = sorted(cruces_ruta, key=lambda c: abs(prog - c[0]))
            for s, nombres in cerca[:3]:
                if abs(prog - s) > 90.0:
                    break
                otros = [n for n in nombres if n and n != mejor]
                if otros:
                    cruza = sorted(otros)[0]
                    break
        nombre = f"{mejor} con {cruza}" if cruza else mejor
        return nombre[:110], mejor, cruza


# ---------------------------------------------------------------------- medir un SQL ya generado
def medir_sql(ruta_sql, carpeta=os.path.join(AQUI, "osm_cache")):
    red = Red(carpeta)
    texto = open(ruta_sql, encoding="utf-8").read()
    bloque = re.search(r"INSERT INTO paraderos[^;]*;", texto, re.S)
    filas = re.findall(r"\((\d+), '([^']*)', (?:NULL|'[^']*'), (-?\d+\.\d+), (-?\d+\.\d+)\)", "".join(re.findall(r"INSERT INTO paraderos[^;]*;", texto, re.S)))
    medidos = [(int(i), n, float(la), float(lo)) for i, n, la, lo in filas if red.cubre(float(la), float(lo))]
    en_cruce = [m for m in medidos if red.distancia_a_cruce(m[2], m[3]) < 15.0]
    junto = [m for m in medidos if red.distancia_a_cruce(m[2], m[3]) < 28.0]
    genericos = [m for m in medidos if m[1].startswith("Paradero ")]
    print(f"{len(filas)} paraderos en el SQL; {len(medidos)} dentro de la zona con calles descargadas")
    if medidos:
        print(f"  dentro de un cruce (<15 m):   {len(en_cruce)}  ({100*len(en_cruce)/len(medidos):.0f} %)")
        print(f"  pegados a una esquina (<28 m): {len(junto)}  ({100*len(junto)/len(medidos):.0f} %)")
        print(f"  con nombre genérico 'Paradero N': {len(genericos)}  ({100*len(genericos)/len(medidos):.0f} %)")


if __name__ == "__main__":
    if len(sys.argv) >= 3 and sys.argv[1] == "--medir":
        medir_sql(sys.argv[2])
    else:
        print(__doc__)
