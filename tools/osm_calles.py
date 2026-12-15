#!/usr/bin/env python3
"""Baja de OpenStreetMap (Overpass) las calles y paraderos reales de las zonas por donde pasan tus rutas.
Guarda un archivo por cuadrícula en tools/osm_cache/ (si ya existe, no lo vuelve a bajar).
Uso: python osm_calles.py [ruta/02_datos.sql]"""
import json, math, os, re, sys, time, urllib.parse, urllib.request
AQUI = os.path.dirname(os.path.abspath(__file__))
SQL = sys.argv[1] if len(sys.argv) > 1 else os.path.join(AQUI, "..", "sql", "02_datos_rutas.sql")
CACHE = os.path.join(AQUI, "osm_cache"); os.makedirs(CACHE, exist_ok=True)
CELDA = 0.02   # grados (~2,2 km)
puntos = [(float(a), float(b)) for a, b in re.findall(r"\(\d+, \d+, (-?\d+\.\d+), (-?\d+\.\d+)\)", open(SQL, encoding="utf-8").read())]
celdas = set()
for la, lo in puntos:
    for dla in (-0.0007, 0, 0.0007):
        for dlo in (-0.0007, 0, 0.0007):
            celdas.add((math.floor((la + dla) / CELDA), math.floor((lo + dlo) / CELDA)))
print(len(puntos), "puntos de trazado ->", len(celdas), "cuadrículas", flush=True)
URLS = ["https://overpass-api.de/api/interpreter"]
LIMITE = time.time() + float(os.environ.get("TIEMPO", "1e9"))   # segundos disponibles en esta tanda
def consultar(s, w, n_, e, intentos=3):
    bb = f"{s:.5f},{w:.5f},{n_:.5f},{e:.5f}"
    q = ('[out:json][timeout:90];('
         f'way["highway"~"^(trunk|primary|secondary|tertiary|unclassified|residential|living_street|trunk_link|primary_link|secondary_link)$"]({bb});'
         f'node["highway"="bus_stop"]({bb});node["public_transport"="platform"]({bb});'
         ');out tags geom;')
    for intento in range(intentos):
        try:
            req = urllib.request.Request(URLS[0], data=urllib.parse.urlencode({"data": q}).encode(),
                                         headers={"User-Agent": "RutaYa-estudiantes/1.0 (proyecto universitario)"})
            return json.load(urllib.request.urlopen(req, timeout=100))["elements"]
        except Exception as ex:
            print(f"   {bb} intento {intento+1} falló: {ex}", flush=True); time.sleep(3 + 3 * intento)
    return None


for n, (i, j) in enumerate(sorted(celdas), 1):
    s, w = i * CELDA, j * CELDA; n_, e = s + CELDA, w + CELDA
    f = os.path.join(CACHE, f"{i}_{j}.json")
    if os.path.exists(f): continue
    if os.environ.get('PARTE') is not None and n % 2 != int(os.environ['PARTE']): continue
    if time.time() > LIMITE: print('TANDA TERMINADA (vuelve a ejecutar)', flush=True); sys.exit(0)
    elementos = consultar(s, w, n_, e)
    if elementos is None:            # la cuadrícula es muy pesada para el servidor: se baja en 4 pedazos
        elementos, ok = {}, True
        ms, mw = (s + n_) / 2, (w + e) / 2
        for (a1, b1, a2, b2) in ((s, w, ms, mw), (s, mw, ms, e), (ms, w, n_, mw), (ms, mw, n_, e)):
            parte = consultar(a1, b1, a2, b2)
            if parte is None: ok = False; break
            for el in parte: elementos[(el["type"], el["id"])] = el
        if not ok:
            print(f"[{n}/{len(celdas)}] {i}_{j}: no se pudo, se reintenta en la próxima tanda", flush=True); continue
        elementos = list(elementos.values())
    json.dump({"elements": elementos}, open(f, "w", encoding="utf-8"), ensure_ascii=False)
    print(f"[{n}/{len(celdas)}] {i}_{j}: {len(elementos)} elementos", flush=True)
    time.sleep(1)
print("LISTO", flush=True)
