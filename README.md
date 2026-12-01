# RutaYa API (`rutayaservice`)

API REST del proyecto **RutaYa** (Spring Boot 3.4 · Java 17 · JPA · MySQL/PostgreSQL).
Entrega a la app las rutas circulares con su trazado y paraderos, y guarda el historial de viajes y los favoritos.

```
App Android (Kotlin)  ──HTTP/JSON──▶  Esta API  ──SQL──▶  Base de datos (MySQL local / PostgreSQL en Render)
```

## Endpoints (v3)

Respuestas: `{"success": true, "data": ...}` o `{"success": false, "error": "mensaje"}`.
La cuenta es **opcional** (correo + contraseña). Sin cuenta la app planifica y viaja; con cuenta guarda favoritos, lugares, contactos de confianza e historial en la nube.
Las rutas marcadas 🔒 exigen la cabecera `Authorization: Bearer <token>` (el token lo devuelve registro/login).

| Método | Ruta | Para qué |
|---|---|---|
| GET | `/` | Comprobar que la API está viva |
| GET | `/api/datos/version` | Versión de los datos de transporte (`config.datos_version`) |
| GET | `/api/datos` | **Todo el catálogo** para guardarlo en el teléfono: rutas (color, horario, pasajes), paraderos, trazados, empresas y lugares populares. La app lo descarga solo cuando cambia la versión y busca rutas sin internet |
| GET | `/api/rutas/trazados` | Todas las rutas con paraderos y trazado |
| GET | `/api/rutas/cercanas?origen_lat&origen_lng&destino_lat&destino_lng&radio=1000` | Solo rutas con paraderos a ≤ radio (m) del origen **y** del destino |
| POST | `/api/auth/registro` · `/api/auth/login` | Devuelven `{token, usuario}` |
| GET/PUT/DELETE 🔒 | `/api/me` | Ver, cambiar nombre, borrar cuenta |
| POST 🔒 | `/api/me/clave` | Cambiar contraseña |
| POST/GET/DELETE 🔒 | `/api/viajes`, `/api/viajes/resumen`, `/api/viajes/{id}` | Historial y estadísticas |
| GET/POST/DELETE 🔒 | `/api/favoritos` | Favoritos |
| GET/POST/DELETE 🔒 | `/api/lugares` | Casa / Trabajo / otros |
| GET/POST/DELETE 🔒 | `/api/contactos` | Contactos de confianza (máx. 5) |
| POST 🔒 | `/api/compartir` | Inicia el viaje compartido → token + enlace |
| PUT/DELETE 🔒 | `/api/compartir/{token}[/ubicacion]` | Actualizar ubicación / SOS / terminar (borra la ubicación) |
| GET | `/api/seguimiento/{token}` y `/seguir.html?t=...` | Lo que ve tu contacto (público, solo con el token) |

Errores: `400` datos inválidos · `401` sin sesión · `404` · `409` · `429` demasiados intentos de login · `500`.
Ejemplos: `pruebas.http`.

## Fechas
En la base todas las fechas (`creado`, `inicio`, `fin`, `actualizado`) son fecha y hora reales (`2026-11-09 17:19:00`, hora de Perú). La API sigue enviando `creado` en milisegundos y `inicio`/`fin` como `dd/MM/yyyy HH:mm` (también acepta `yyyy-MM-dd HH:mm:ss`).

## Seguridad
Contraseñas con PBKDF2-SHA256 (210 000 iteraciones), JWT HS256 de 30 días, límite de 5 intentos fallidos/15 min. Define `JWT_SECRET` (cadena larga aleatoria) en producción.

## Convertir tus rutas dibujadas (Google My Maps .kml o geojson.io → SQL)
Guía completa: `tools/LEEME_RUTAS.md`. Resumen:
```
python tools/geojson_a_sql.py ../mis_rutas/RutasKML -o sql/02_datos_rutas.sql
```
- **KML de My Maps** (recomendado): una ruta de conducción por combi con 3 puntos (A inicio, B donde da la vuelta, C regreso); se parte sola en Ida y Vuelta. El color de la línea en My Maps (o la palabra del nombre: Morada, Verde...) es el color de la ruta en la app.
- Los paraderos se generan solos y se comparten entre las rutas que pasan a menos de 40 m.
- El SQL generado **se puede ejecutar varias veces sin borrar cuentas**: reemplaza paraderos y trazados, actualiza las rutas (ids estables guardados en `tools/ids_rutas.json`), borra las que ya no existen y sube `config.datos_version` para que los teléfonos se actualicen.

## Estructura del proyecto

```
sql/                    Scripts que TÚ ejecutas para crear tablas y cargar datos
  01_crear_tablas.sql     Versión 3 (18 tablas). BORRA y crea todo: empresas, rutas, paraderos, ruta_paraderos,
                          ruta_puntos, puntos_interes, config, usuarios, viajes, favoritos, lugares, contactos,
                          comparticiones, codigos_correo, calificaciones, reportes, reporte_confirmaciones, notificaciones
  02_datos_rutas.sql      Tus rutas (lo genera tools/geojson_a_sql.py)
  03_migrar_v3.sql        Pasa una base v2 a v3 SIN borrar datos (alternativa a 01)
  02_datos_linea1.sql     Demo antiguo (v2, ya no se usa)
src/main/java/com/rutaya/service/
  entity/       Una clase por tabla
  repository/   Consultas a la base de datos
  service/      Lógica y validaciones
  controller/   Los endpoints
  dto/          Forma del JSON que entra y sale
  exception/    Errores con formato uniforme
src/main/resources/application.properties   Configuración (lee variables de entorno)
Dockerfile      Para desplegar en Render
pruebas.http    Peticiones de prueba
```

## Variables de entorno

La API lee su conexión a la base de datos de estas variables (así no hay contraseñas en el código ni en GitHub):

| Variable | Qué es | Valor por defecto (tu PC) |
|---|---|---|
| `SPRING_DATASOURCE_URL` | Dirección JDBC de la base | `jdbc:mysql://localhost:3306/rutayaservice?...` (XAMPP) |
| `SPRING_DATASOURCE_USERNAME` | Usuario de la base | `root` |
| `SPRING_DATASOURCE_PASSWORD` | Contraseña de la base | *(vacía)* |
| `JWT_SECRET` | Clave para firmar sesiones | *(valor de desarrollo)* |
| `PORT` | Puerto de la API | `8080` (Render lo define solo) |

## A) Probar en tu PC (MySQL de XAMPP)

1. Abre **XAMPP** y enciende **MySQL** (Apache no hace falta).
2. En **phpMyAdmin** crea una base de datos llamada `rutayaservice` (cotejamiento `utf8mb4_general_ci`).
3. Selecciona esa base → pestaña **Importar** → ejecuta primero `sql/01_crear_tablas.sql` y luego `sql/02_datos_linea1.sql`.
4. Abre esta carpeta en **IntelliJ IDEA** (como proyecto Maven), espera a que descargue las dependencias y ejecuta `RutayaServiceApplication`.
   Si tu MySQL tiene contraseña: *Run → Edit Configurations → Environment variables* → `SPRING_DATASOURCE_PASSWORD=tu_clave`.
5. Abre `http://localhost:8080/api/rutas/trazados`: debes ver la Línea 1 con 27 paraderos y 117 puntos de trazado.
6. Prueba el resto con `pruebas.http`.

## B) Desplegar en Render (PostgreSQL)

1. **Base de datos:** en Render → *New* → *PostgreSQL*. Cuando esté lista, abre su página y anota *Hostname*, *Port*, *Database*, *Username* y *Password* (usa el hostname **External** para conectarte desde tu PC).
2. **Crear las tablas:** conecta **pgAdmin** a esa base (clic derecho en *Servers* → *Register* → *Server*; en *SSL* usa `require`), abre *Query Tool* y ejecuta `sql/01_crear_tablas.sql` y luego `sql/02_datos_linea1.sql`.
3. **GitHub:** sube esta carpeta a **tu propio repositorio** (no subas contraseñas).
4. **Servicio web:** en Render → *New* → *Web Service* → *Public Git Repository* con la URL de tu repo → lenguaje **Docker**.
5. **Variables de entorno** del servicio (sección *Environment*):
   - `SPRING_DATASOURCE_URL` = `jdbc:postgresql://HOSTNAME-INTERNO:5432/NOMBRE_BASE` (usa el hostname **Internal** de la base)
   - `SPRING_DATASOURCE_USERNAME` = el usuario
   - `SPRING_DATASOURCE_PASSWORD` = la contraseña
6. Despliega y abre `https://TU-SERVICIO.onrender.com/api/rutas/trazados`.

> En el plan gratuito, Render duerme el servicio tras un rato sin uso: la primera petición puede tardar cerca de un minuto. La base gratuita también puede caducar a las pocas semanas; revisa las condiciones vigentes de Render.

## Cambiar o agregar datos

Se hace con SQL desde phpMyAdmin o pgAdmin (por ejemplo, un `UPDATE rutas SET precio = 2.50 WHERE id = 8;`).
Para agregar una ruta nueva se insertan filas en `rutas`, `paraderos`, `ruta_paraderos` y `ruta_puntos`
siguiendo el formato de `sql/02_datos_linea1.sql`.
