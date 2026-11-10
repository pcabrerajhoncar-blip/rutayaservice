-- =====================================================================
-- RutaYa API - Paso 1: crear las tablas
-- Compatible con MySQL/MariaDB (XAMPP) y PostgreSQL (Render, Neon, Supabase).
-- Ejecutar completo en phpMyAdmin / pgAdmin / DBeaver (Query Tool).
-- OJO: este script BORRA las tablas si ya existen y las vuelve a crear.
-- Versión 2: añade cuentas de usuario (opcionales en la app), lugares, contactos de
-- confianza y ubicación compartida. Los viajes y favoritos ahora pertenecen a una cuenta.
-- =====================================================================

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

-- Una ruta de transporte (ej.: la Línea 1, una combi circular)
CREATE TABLE rutas (
    id              INTEGER       NOT NULL,
    nombre          VARCHAR(120)  NOT NULL,
    tipo_transporte VARCHAR(40)   NOT NULL,
    descripcion     VARCHAR(255),
    es_circular     BOOLEAN       NOT NULL,
    minutos_vuelta  INTEGER,
    frecuencia_min  INTEGER,
    precio          DECIMAL(6,2),
    CONSTRAINT pk_rutas PRIMARY KEY (id)
);

-- Un paradero (punto geográfico donde sube/baja la gente). Un mismo paradero puede
-- pertenecer a varias rutas: por eso las rutas lo referencian en ruta_paraderos.
CREATE TABLE paraderos (
    id        INTEGER          NOT NULL,
    nombre    VARCHAR(120)     NOT NULL,
    direccion VARCHAR(200),
    latitud   DOUBLE PRECISION NOT NULL,
    longitud  DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_paraderos PRIMARY KEY (id)
);
-- Acelera la búsqueda de paraderos cercanos a un punto
CREATE INDEX idx_paraderos_coord ON paraderos (latitud, longitud);

-- Qué paraderos tiene cada ruta y en qué orden (relación muchos a muchos)
CREATE TABLE ruta_paraderos (
    ruta_id              INTEGER NOT NULL,
    orden                INTEGER NOT NULL,
    paradero_id          INTEGER NOT NULL,
    minutos_desde_inicio INTEGER,
    CONSTRAINT pk_ruta_paraderos PRIMARY KEY (ruta_id, orden),
    CONSTRAINT fk_rp_ruta     FOREIGN KEY (ruta_id)     REFERENCES rutas (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_paradero FOREIGN KEY (paradero_id) REFERENCES paraderos (id)
);

-- Los puntos del trazado de la ruta (la "línea roja" del mapa), en orden
CREATE TABLE ruta_puntos (
    ruta_id  INTEGER          NOT NULL,
    orden    INTEGER          NOT NULL,
    latitud  DOUBLE PRECISION NOT NULL,
    longitud DOUBLE PRECISION NOT NULL,
    CONSTRAINT pk_ruta_puntos PRIMARY KEY (ruta_id, orden),
    CONSTRAINT fk_pt_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE CASCADE
);

CREATE INDEX idx_rp_paradero ON ruta_paraderos (paradero_id);

-- ---------------------------------------------------------------------
-- Cuentas (la app funciona sin cuenta; se pide solo para guardar en la nube)
-- ---------------------------------------------------------------------
-- La contraseña NUNCA se guarda: solo su hash (PBKDF2 con sal). "creado" = fecha y hora en que se guardó la fila.
CREATE TABLE usuarios (
    id         VARCHAR(36)  NOT NULL,
    correo     VARCHAR(120) NOT NULL,
    nombre     VARCHAR(80)  NOT NULL,
    clave_hash VARCHAR(200) NOT NULL,
    creado     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uq_usuarios_correo UNIQUE (correo)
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
    creado         TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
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
    creado     TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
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
    creado     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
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
    actualizado   TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activo        BOOLEAN          NOT NULL,
    sos           BOOLEAN          NOT NULL,
    creado        TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_comparticiones PRIMARY KEY (id),
    CONSTRAINT uq_comparticiones_token UNIQUE (token),
    CONSTRAINT fk_comp_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);
CREATE INDEX idx_comp_usuario ON comparticiones (usuario_id);
