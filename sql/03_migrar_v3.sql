-- =====================================================================
-- RutaYa API - Migrar una base de la versión 2 a la versión 3 SIN borrar datos.
-- Úsalo solo si ya tienes cuentas/viajes que quieres conservar. Si empiezas de cero,
-- usa 01_crear_tablas.sql (que ya trae todo lo de la versión 3).
-- Compatible con PostgreSQL y MySQL 8. Ejecutar una sola vez.
-- =====================================================================

-- ---- Tablas nuevas que otras referencian
CREATE TABLE empresas (
    id          INTEGER      NOT NULL,
    nombre      VARCHAR(120) NOT NULL,
    telefono    VARCHAR(20),
    descripcion VARCHAR(255),
    CONSTRAINT pk_empresas PRIMARY KEY (id)
);

-- ---- Columnas nuevas
ALTER TABLE rutas ADD COLUMN precio_medio DECIMAL(6,2);
ALTER TABLE rutas ADD COLUMN hora_inicio TIME;
ALTER TABLE rutas ADD COLUMN hora_fin TIME;
ALTER TABLE rutas ADD COLUMN color VARCHAR(7);
ALTER TABLE rutas ADD COLUMN empresa_id INTEGER;
ALTER TABLE rutas ADD CONSTRAINT fk_ruta_empresa FOREIGN KEY (empresa_id) REFERENCES empresas (id) ON DELETE SET NULL;

ALTER TABLE usuarios ADD COLUMN rol VARCHAR(10) NOT NULL DEFAULT 'usuario';
ALTER TABLE usuarios ADD COLUMN verificado BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE usuarios ADD CONSTRAINT ck_usuarios_rol CHECK (rol IN ('usuario', 'admin'));

CREATE INDEX idx_viajes_ruta ON viajes (ruta_id);

-- ---- Resto de tablas nuevas
CREATE TABLE puntos_interes (
    id        INTEGER          NOT NULL,
    nombre    VARCHAR(120)     NOT NULL,
    categoria VARCHAR(20)      NOT NULL,
    direccion VARCHAR(200),
    latitud   DOUBLE PRECISION NOT NULL,
    longitud  DOUBLE PRECISION NOT NULL,
    activo    BOOLEAN          NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_puntos_interes PRIMARY KEY (id)
);

CREATE TABLE config (
    clave       VARCHAR(40)  NOT NULL,
    valor       VARCHAR(200) NOT NULL,
    actualizado TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_config PRIMARY KEY (clave)
);
INSERT INTO config (clave, valor) VALUES ('datos_version', '1');

CREATE TABLE codigos_correo (
    id          VARCHAR(36)  NOT NULL,
    usuario_id  VARCHAR(36)  NOT NULL,
    proposito   VARCHAR(12)  NOT NULL,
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

CREATE TABLE reportes (
    id          VARCHAR(36)      NOT NULL,
    usuario_id  VARCHAR(36)      NOT NULL,
    ruta_id     INTEGER,
    paradero_id INTEGER,
    tipo        VARCHAR(20)      NOT NULL,
    descripcion VARCHAR(300),
    latitud     DOUBLE PRECISION,
    longitud    DOUBLE PRECISION,
    estado      VARCHAR(12)      NOT NULL DEFAULT 'activo',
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

CREATE TABLE reporte_confirmaciones (
    reporte_id VARCHAR(36) NOT NULL,
    usuario_id VARCHAR(36) NOT NULL,
    creado     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_reporte_confirmaciones PRIMARY KEY (reporte_id, usuario_id),
    CONSTRAINT fk_conf_reporte FOREIGN KEY (reporte_id) REFERENCES reportes (id) ON DELETE CASCADE,
    CONSTRAINT fk_conf_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE
);

CREATE TABLE notificaciones (
    id         VARCHAR(36)  NOT NULL,
    usuario_id VARCHAR(36),
    tipo       VARCHAR(12)  NOT NULL DEFAULT 'aviso',
    titulo     VARCHAR(120) NOT NULL,
    mensaje    VARCHAR(500) NOT NULL,
    ruta_id    INTEGER,
    leida      BOOLEAN      NOT NULL DEFAULT FALSE,
    vence      TIMESTAMP    NULL DEFAULT NULL,
    creado     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_notificaciones PRIMARY KEY (id),
    CONSTRAINT fk_notif_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT fk_notif_ruta FOREIGN KEY (ruta_id) REFERENCES rutas (id) ON DELETE SET NULL
);
CREATE INDEX idx_notif_usuario ON notificaciones (usuario_id, creado);
