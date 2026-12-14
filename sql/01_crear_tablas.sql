-- =====================================================================
-- RutaYa API - Paso 1: crear las tablas (versión 3)
-- Compatible con PostgreSQL (Neon, Render, Supabase) y MySQL 8 / MariaDB (XAMPP).
-- Ejecutar COMPLETO en el SQL Editor de Neon (botón Run) o en phpMyAdmin / pgAdmin.
-- OJO: este script BORRA las tablas si ya existen y las vuelve a crear (se pierden cuentas y viajes).
--      Si ya tienes datos que quieres conservar, usa 03_migrar_v3.sql en vez de este.
--
-- Versión 3 añade: empresas, puntos de interés, calificaciones, reportes (con confirmaciones),
-- notificaciones, códigos por correo y configuración; y columnas nuevas en rutas y usuarios.
-- =====================================================================

DROP TABLE IF EXISTS reporte_confirmaciones;
DROP TABLE IF EXISTS reportes;
DROP TABLE IF EXISTS calificaciones;
DROP TABLE IF EXISTS notificaciones;
DROP TABLE IF EXISTS codigos_correo;
DROP TABLE IF EXISTS puntos_interes;
DROP TABLE IF EXISTS config;
DROP TABLE IF EXISTS comparticiones;
DROP TABLE IF EXISTS contactos;
DROP TABLE IF EXISTS lugares;
DROP TABLE IF EXISTS favoritos;
DROP TABLE IF EXISTS viajes;
DROP TABLE IF EXISTS usuarios;
DROP TABLE IF EXISTS ruta_puntos;
DROP TABLE IF EXISTS ruta_paraderos;
DROP TABLE IF EXISTS paraderos;
DROP TABLE IF EXISTS rutas;
DROP TABLE IF EXISTS empresas;

-- =====================================================================
-- 1. TRANSPORTE (catálogo que se descarga al teléfono)
-- =====================================================================

-- Empresa o asociación que opera una o varias rutas
CREATE TABLE empresas (
    id          INTEGER      NOT NULL,
    nombre      VARCHAR(120) NOT NULL,
    telefono    VARCHAR(20),
    descripcion VARCHAR(255),
    CONSTRAINT pk_empresas PRIMARY KEY (id)
);

-- Una ruta de transporte en UN sentido (ej.: "Línea Morada B – Ida")
CREATE TABLE rutas (
    id              INTEGER       NOT NULL,
    nombre          VARCHAR(120)  NOT NULL,
    tipo_transporte VARCHAR(40)   NOT NULL,
    descripcion     VARCHAR(255),
    es_circular     BOOLEAN       NOT NULL,
    minutos_vuelta  INTEGER,
    frecuencia_min  INTEGER,
    precio          DECIMAL(6,2),               -- pasaje entero
    precio_medio    DECIMAL(6,2),               -- medio pasaje (universitario / escolar)
    hora_inicio     TIME,                       -- primera salida del día
    hora_fin        TIME,                       -- última salida del día
    color           VARCHAR(7),                 -- color de la línea en el mapa, ej. #7C3AED
    modalidad       VARCHAR(20)   NOT NULL DEFAULT 'NORMAL',  -- NORMAL | LLENA_Y_SALE (sale cuando se llena)
    empresa_id      INTEGER,
    CONSTRAINT pk_rutas PRIMARY KEY (id),
    CONSTRAINT fk_ruta_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id) ON DELETE SET NULL
);

-- Un paradero (punto donde sube/baja la gente). Un mismo paradero puede pertenecer a varias rutas.
CREATE TABLE paraderos (
    id        INTEGER          NOT NULL,
    nombre    VARCHAR(120)     NOT NULL,
    direccion VARCHAR(200),
    latitud   DOUBLE PRECISION NOT NULL,
    longitud  DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_paraderos PRIMARY KEY (id)
);
CREATE INDEX idx_paraderos_coord ON paraderos (latitud, longitud);

-- Qué paraderos tiene cada ruta y en qué orden (muchos a muchos)
CREATE TABLE ruta_paraderos (
    ruta_id              INTEGER NOT NULL,
    orden                INTEGER NOT NULL,
    paradero_id          INTEGER NOT NULL,
    minutos_desde_inicio INTEGER,
    CONSTRAINT pk_ruta_paraderos PRIMARY KEY (ruta_id, orden),
    CONSTRAINT fk_rp_ruta     FOREIGN KEY (ruta_id)     REFERENCES rutas (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_paradero FOREIGN KEY (paradero_id) REFERENCES paraderos (id)
);
CREATE INDEX idx_rp_paradero ON ruta_paraderos (paradero_id);

-- Los puntos del trazado de la ruta (la línea del mapa), en orden
CREATE TABLE ruta_puntos (
    ruta_id  INTEGER          NOT NULL,
    orden    INTEGER          NOT NULL,
    latitud  DOUBLE PRECISION NOT NULL,
    longitud DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_ruta_puntos PRIMARY KEY (ruta_id, orden),
    CONSTRAINT fk_pt_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE CASCADE
);

-- Lugares populares (universidades, mercados, hospitales...) que la app muestra como atajos
CREATE TABLE puntos_interes (
    id        INTEGER          NOT NULL,
    nombre    VARCHAR(120)     NOT NULL,
    categoria VARCHAR(20)      NOT NULL,       -- universidad, mercado, hospital, plaza, centro_comercial, terminal, otro
    direccion VARCHAR(200),
    latitud   DOUBLE PRECISION NOT NULL,
    longitud  DOUBLE PRECISION NOT NULL,
    activo    BOOLEAN          NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_puntos_interes PRIMARY KEY (id)
);

-- Configuración general en pares clave/valor.
-- datos_version cambia cada vez que se cargan rutas: así el teléfono sabe cuándo volver a descargarlas.
CREATE TABLE config (
    clave       VARCHAR(40)  NOT NULL,
    valor       VARCHAR(200) NOT NULL,
    actualizado TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_config PRIMARY KEY (clave)
);
INSERT INTO config (clave, valor) VALUES ('datos_version', '0');

-- =====================================================================
-- 2. CUENTAS (la app funciona sin cuenta; se pide solo para guardar en la nube)
-- =====================================================================

-- La contraseña NUNCA se guarda: solo su hash (PBKDF2 con sal). "creado" = fecha y hora en que se guardó la fila.
CREATE TABLE usuarios (
    id         VARCHAR(36)  NOT NULL,
    correo     VARCHAR(120) NOT NULL,
    nombre     VARCHAR(80)  NOT NULL,
    clave_hash VARCHAR(200) NOT NULL,
    rol        VARCHAR(10)  NOT NULL DEFAULT 'usuario',   -- usuario | admin
    verificado BOOLEAN      NOT NULL DEFAULT FALSE,       -- confirmó su correo
    creado     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uq_usuarios_correo UNIQUE (correo),
    CONSTRAINT ck_usuarios_rol CHECK (rol IN ('usuario', 'admin'))
);

-- Historial de viajes de cada cuenta
CREATE TABLE viajes (
    id               VARCHAR(36)  NOT NULL,
    usuario_id       VARCHAR(36)  NOT NULL,
    ruta_id          INTEGER,
    ruta_nombre      VARCHAR(120) NOT NULL,
    tipo_transporte  VARCHAR(40),
    origen           VARCHAR(200),
    destino          VARCHAR(200),
    paradero_subida  VARCHAR(120),
    paradero_bajada  VARCHAR(120),
    costo            DECIMAL(6,2),
    minutos          INTEGER,
    inicio           TIMESTAMP    NULL DEFAULT NULL,
    fin              TIMESTAMP    NULL DEFAULT NULL,
    estado           VARCHAR(20)  NOT NULL,
    creado           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_viajes PRIMARY KEY (id),
    CONSTRAINT fk_viaje_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_viaje_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE SET NULL
);
CREATE INDEX idx_viajes_usuario ON viajes (usuario_id, creado);
CREATE INDEX idx_viajes_ruta ON viajes (ruta_id);

-- Rutas favoritas de cada cuenta
CREATE TABLE favoritos (
    id             VARCHAR(36)      NOT NULL,
    usuario_id     VARCHAR(36)      NOT NULL,
    ruta_id        INTEGER          NOT NULL,
    nombre         VARCHAR(120)     NOT NULL,
    origen_texto   VARCHAR(200),
    destino_texto  VARCHAR(200),
    origen_lat     DOUBLE PRECISION NOT NULL,
    origen_lng     DOUBLE PRECISION NOT NULL,
    destino_lat    DOUBLE PRECISION NOT NULL,
    destino_lng    DOUBLE PRECISION NOT NULL,
    creado         TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_favoritos PRIMARY KEY (id),
    CONSTRAINT fk_fav_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_fav_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE CASCADE
);
CREATE INDEX idx_favoritos_usuario ON favoritos (usuario_id, creado);

-- Lugares guardados (tipo: casa, trabajo u otro)
CREATE TABLE lugares (
    id         VARCHAR(36)      NOT NULL,
    usuario_id VARCHAR(36)      NOT NULL,
    tipo       VARCHAR(10)      NOT NULL,
    nombre     VARCHAR(80)      NOT NULL,
    direccion  VARCHAR(200),
    latitud    DOUBLE PRECISION NOT NULL,
    longitud   DOUBLE PRECISION NOT NULL,
    creado     TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_lugares PRIMARY KEY (id),
    CONSTRAINT fk_lugar_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);
CREATE INDEX idx_lugares_usuario ON lugares (usuario_id);

-- Personas de confianza (a quienes se les envía el enlace de WhatsApp)
CREATE TABLE contactos (
    id         VARCHAR(36) NOT NULL,
    usuario_id VARCHAR(36) NOT NULL,
    nombre     VARCHAR(80) NOT NULL,
    telefono   VARCHAR(20) NOT NULL,
    creado     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_contactos PRIMARY KEY (id),
    CONSTRAINT fk_contacto_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);
CREATE INDEX idx_contactos_usuario ON contactos (usuario_id);

-- Viaje compartido: lo que ve la persona de confianza en el enlace. La ubicación se
-- BORRA (latitud/longitud = NULL) cuando el viaje termina o se deja de compartir.
CREATE TABLE comparticiones (
    id            VARCHAR(36)      NOT NULL,
    token         VARCHAR(40)      NOT NULL,
    usuario_id    VARCHAR(36)      NOT NULL,
    nombre        VARCHAR(80)      NOT NULL,
    ruta_nombre   VARCHAR(120),
    destino       VARCHAR(200),
    latitud       DOUBLE PRECISION,
    longitud      DOUBLE PRECISION,
    actualizado   TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activo        BOOLEAN          NOT NULL,
    sos           BOOLEAN          NOT NULL,
    creado        TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_comparticiones PRIMARY KEY (id),
    CONSTRAINT uq_comparticiones_token UNIQUE (token),
    CONSTRAINT fk_comp_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);
CREATE INDEX idx_comp_usuario ON comparticiones (usuario_id);

-- Códigos de 6 dígitos enviados por correo (recuperar contraseña o verificar la cuenta).
-- Solo se guarda el hash del código; vence en minutos y se puede usar una sola vez.
CREATE TABLE codigos_correo (
    id          VARCHAR(36)  NOT NULL,
    usuario_id  VARCHAR(36)  NOT NULL,
    proposito   VARCHAR(12)  NOT NULL,                    -- recuperar | verificar
    codigo_hash VARCHAR(200) NOT NULL,
    vence       TIMESTAMP    NOT NULL,
    usado       BOOLEAN      NOT NULL DEFAULT FALSE,
    intentos    INTEGER      NOT NULL DEFAULT 0,
    creado      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_codigos_correo PRIMARY KEY (id),
    CONSTRAINT fk_codigo_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_codigo_proposito CHECK (proposito IN ('recuperar', 'verificar'))
);
CREATE INDEX idx_codigos_usuario ON codigos_correo (usuario_id, proposito);

-- =====================================================================
-- 3. COMUNIDAD
-- =====================================================================

-- Calificación de una ruta: una por usuario y ruta (si vuelve a calificar, se actualiza)
CREATE TABLE calificaciones (
    id          VARCHAR(36)  NOT NULL,
    usuario_id  VARCHAR(36)  NOT NULL,
    ruta_id     INTEGER      NOT NULL,
    estrellas   SMALLINT     NOT NULL,
    comentario  VARCHAR(300),
    creado      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_calificaciones PRIMARY KEY (id),
    CONSTRAINT uq_calificacion_usuario_ruta UNIQUE (usuario_id, ruta_id),
    CONSTRAINT fk_calif_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_calif_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE CASCADE,
    CONSTRAINT ck_calif_estrellas CHECK (estrellas BETWEEN 1 AND 5)
);
CREATE INDEX idx_calif_ruta ON calificaciones (ruta_id);

-- Reportes de la comunidad: tráfico, desvío, combi llena, seguridad... Caducan solos (columna vence).
CREATE TABLE reportes (
    id          VARCHAR(36)      NOT NULL,
    usuario_id  VARCHAR(36)      NOT NULL,
    ruta_id     INTEGER,
    paradero_id INTEGER,
    tipo        VARCHAR(20)      NOT NULL,   -- trafico, desvio, llena, no_paso, seguridad, otro
    descripcion VARCHAR(300),
    latitud     DOUBLE PRECISION,
    longitud    DOUBLE PRECISION,
    estado      VARCHAR(12)      NOT NULL DEFAULT 'activo',   -- activo | oculto (lo ocultó un admin)
    vence       TIMESTAMP        NOT NULL,
    creado      TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_reportes PRIMARY KEY (id),
    CONSTRAINT fk_rep_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_rep_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE SET NULL,
    CONSTRAINT fk_rep_paradero FOREIGN KEY (paradero_id) REFERENCES paraderos (id) ON DELETE SET NULL,
    CONSTRAINT ck_rep_tipo CHECK (tipo IN ('trafico', 'desvio', 'llena', 'no_paso', 'seguridad', 'otro')),
    CONSTRAINT ck_rep_estado CHECK (estado IN ('activo', 'oculto'))
);
CREATE INDEX idx_reportes_vence ON reportes (estado, vence);
CREATE INDEX idx_reportes_ruta ON reportes (ruta_id);

-- "Yo también lo vi": una confirmación por persona y reporte
CREATE TABLE reporte_confirmaciones (
    reporte_id VARCHAR(36) NOT NULL,
    usuario_id VARCHAR(36) NOT NULL,
    creado     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_reporte_confirmaciones PRIMARY KEY (reporte_id, usuario_id),
    CONSTRAINT fk_conf_reporte FOREIGN KEY (reporte_id) REFERENCES reportes (id) ON DELETE CASCADE,
    CONSTRAINT fk_conf_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

-- Avisos de la campanita. usuario_id NULL = aviso para todos (ej.: "La Línea 5 no opera hoy").
CREATE TABLE notificaciones (
    id         VARCHAR(36)  NOT NULL,
    usuario_id VARCHAR(36),
    tipo       VARCHAR(12)  NOT NULL DEFAULT 'aviso',   -- aviso, ruta, reporte, cuenta
    titulo     VARCHAR(120) NOT NULL,
    mensaje    VARCHAR(500) NOT NULL,
    ruta_id    INTEGER,
    leida      BOOLEAN      NOT NULL DEFAULT FALSE,     -- solo para avisos personales
    vence      TIMESTAMP    NULL DEFAULT NULL,
    creado     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_notificaciones PRIMARY KEY (id),
    CONSTRAINT fk_notif_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE SET NULL
);
CREATE INDEX idx_notif_usuario ON notificaciones (usuario_id, creado);
