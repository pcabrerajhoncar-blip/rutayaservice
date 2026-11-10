# Cómo crear tus rutas y paraderos (geojson.io → SQL)

## Idea en 30 segundos
Tú **solo dibujas el trazo** de cada ruta. El programa:
1. respeta los paraderos que tú pongas a mano (con nombre),
2. crea paraderos nuevos cada ~250 m donde falten,
3. hace que **un paradero pertenezca a todas las rutas que pasan cerca** (a menos de 40 m), aunque no coincida con un punto del trazo,
4. los ordena solos a lo largo de cada recorrido.

## Paso 1 · Dibujar una ruta en geojson.io
1. Entra a https://geojson.io y acércate a Chiclayo.
2. Herramienta **línea** (Draw a line): haz clic siguiendo las calles por donde pasa la combi; doble clic para terminar. Mientras más clics en las curvas, mejor.
3. Clic sobre la línea → pestaña de propiedades (opcional). Puedes poner: `nombre`, `precio`, `frecuencia`, `tipo`, `vuelta` (minutos), `circular` (`true` si es circuito).
4. Menú **Save → GeoJSON** y guarda el archivo en la carpeta `rutas/`.

## Paso 2 · Nombres de archivo e ida / vuelta
- Cada **sentido** es una ruta distinta y se guarda en su propio archivo:
  `L05_ida.geojson` → "L05 – Ida"      `L05_vuelta.geojson` → "L05 – Vuelta"
- La **vuelta puede ser otra calle** (dibújala aparte). Si pasa por las mismas calles, usa `--generar-vuelta` y solo dibuja la ida: el programa crea la vuelta invirtiendo el trazo.
- Una ruta de un solo sentido (circuito): `L07.geojson` con la propiedad `circular = true`.
- Los paraderos que queden a menos de 40 m de ambos sentidos se **comparten** solos.

## Paso 3 · Paraderos propios (MIXTO)
Opcional. Los que quieras con nombre (plazas, mercados, hospitales...) ponlos en **un solo archivo**:
1. En geojson.io usa la herramienta **punto (marker)** y márcalos.
2. A cada punto agrégale la propiedad `nombre` (ej.: `Plaza de Armas`).
3. Guarda como `paraderos.geojson`.
No hace falta que caigan exactamente sobre el trazo: basta que queden a menos de 40 m.
Los demás paraderos (los que no pongas tú) se generan solos como "Paradero 1007", etc.

## Paso 4 · Convertir a SQL
En una terminal, dentro de la carpeta `tools`:
```
python geojson_a_sql.py rutas --paraderos paraderos.geojson --generar-vuelta -o ../sql/02_datos_rutas.sql
```
Para probarlo con el ejemplo incluido:
```
python geojson_a_sql.py ejemplo/rutas --paraderos ejemplo/paraderos.geojson --generar-vuelta -o ../sql/02_datos_rutas.sql
```
El programa imprime cuántas rutas y paraderos hay, cuáles se **comparten**, y avisos (paraderos que no tocan ninguna ruta, rutas con pocos paraderos).

Opciones útiles: `--cada 200` (paraderos más seguidos), `--desvio 50` (aceptar paraderos más alejados del trazo), `--inicio-ruta 100`, `--inicio-paradero 1000`.

### Nombres de calles reales (opcional)
Agrega `--nombres-calles` y los paraderos generados se llamarán `Paradero Av. Chiclayo`, `Paradero Av. Chiclayo (2)`... Consulta OpenStreetMap por internet (≈1 segundo por paradero; con 300 paraderos ~5 minutos) y guarda un caché `nombres_cache.json` para no repetir. Si falla una consulta, ese paradero se queda con nombre genérico. Puedes cambiar cualquier nombre después en phpMyAdmin (tabla `paraderos`, columna `nombre`).

## Paso 5 · Cargar en la base de datos
En phpMyAdmin (base `rutayaservice`) ejecuta, en este orden:
1. `sql/01_crear_tablas.sql` (borra y recrea todo),
2. `sql/02_datos_rutas.sql` (tus rutas). El demo `02_datos_linea1.sql` ya no hace falta.
Reinicia la API y busca una ruta en la app.

## Si una búsqueda "no encuentra rutas"
- El origen o el destino está a más de la caminata máxima (Configuración → Caminata) de los paraderos de las rutas. Aumenta paraderos (`--cada 200`) o la caminata.
- La app descarta planes donde caminarías más de lo que viajas en combi, o donde ir caminando directo es igual de rápido.
