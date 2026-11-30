-- =====================================================================
-- SABROSOMETRO - Proyecto Final Bases de Datos Avanzadas - Entrega 2
-- 01_create.sql : creación de tablas, restricciones, índices y vista
-- Motor: PostgreSQL 13+ (base de datos con codificación UTF8)
-- Cada comentario "-- RN-xx" marca la línea que implementa esa regla de negocio
-- declarativa de la Entrega 1 (RN-01 a RN-12). RN-13, RN-14 y RN-15 son triggers
-- y están en 03_procedimientos_triggers.sql.
-- =====================================================================

DROP TABLE IF EXISTS favorito, voto_ocasion, ocasion, calificacion_plato,
                     calificacion_restaurante, comentario, historial_precio_plato,
                     plato, restaurante, usuario CASCADE;

CREATE EXTENSION IF NOT EXISTS pgcrypto;   -- hash con sal para contraseñas (RNF-01)

-- ---------------------------------------------------------------------
-- USUARIO
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id_usuario       SERIAL PRIMARY KEY,                                   -- RN-01
    nombre           VARCHAR(100) NOT NULL,
    correo           VARCHAR(150) NOT NULL UNIQUE,                         -- RN-02
    contrasena_hash  VARCHAR(255) NOT NULL,                                -- RNF-01 (nunca texto plano)
    rol              VARCHAR(15)  NOT NULL DEFAULT 'cliente'               -- RN-05
                     CONSTRAINT ck_usuario_rol
                     CHECK (rol IN ('cliente', 'dueño', 'administrador')), -- RN-03
    estado           VARCHAR(12)  NOT NULL DEFAULT 'activo'                -- RN-05
                     CONSTRAINT ck_usuario_estado
                     CHECK (estado IN ('activo', 'suspendido')),           -- RN-04
    fecha_registro   DATE NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT ck_usuario_correo CHECK (correo LIKE '%_@_%._%')
);

-- ---------------------------------------------------------------------
-- RESTAURANTE
-- promedio_general y total_calificaciones los mantiene el trigger RN-13
-- ---------------------------------------------------------------------
CREATE TABLE restaurante (
    id_restaurante       SERIAL PRIMARY KEY,                               -- RN-01
    id_dueno             INT REFERENCES usuario (id_usuario)
                         ON DELETE RESTRICT,                               -- dueño del restaurante (opcional)
    nombre               VARCHAR(120) NOT NULL,
    tipo_comida          VARCHAR(60)  NOT NULL,
    direccion            VARCHAR(200) NOT NULL,
    zona                 VARCHAR(60)  NOT NULL,
    telefono             VARCHAR(20),
    hora_apertura        TIME NOT NULL,
    hora_cierre          TIME NOT NULL,
    promedio_general     NUMERIC(3,2) NOT NULL DEFAULT 0                   -- RN-13
                         CONSTRAINT ck_restaurante_promedio
                         CHECK (promedio_general BETWEEN 0 AND 5),
    total_calificaciones INT NOT NULL DEFAULT 0                            -- RN-13
                         CONSTRAINT ck_restaurante_total CHECK (total_calificaciones >= 0),
    CONSTRAINT uq_restaurante_nombre_dir UNIQUE (nombre, direccion),
    CONSTRAINT ck_restaurante_horario CHECK (hora_apertura <> hora_cierre)
);

-- ---------------------------------------------------------------------
-- PLATO
-- id_usuario_modifico: quién hizo el último cambio; lo usa el trigger RN-15
-- ---------------------------------------------------------------------
CREATE TABLE plato (
    id_plato            SERIAL PRIMARY KEY,                                -- RN-01
    id_restaurante      INT NOT NULL REFERENCES restaurante (id_restaurante)
                        ON DELETE RESTRICT,                                -- RN-06, RN-12
    nombre              VARCHAR(120) NOT NULL,
    descripcion         TEXT,
    precio              NUMERIC(10,2) NOT NULL
                        CONSTRAINT ck_plato_precio CHECK (precio > 0),     -- RN-07
    id_usuario_modifico INT REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    CONSTRAINT uq_plato_nombre UNIQUE (id_restaurante, nombre)
);

-- ---------------------------------------------------------------------
-- HISTORIAL DE PRECIO DEL PLATO (lo llena el trigger RN-15 / RNF-06)
-- ---------------------------------------------------------------------
CREATE TABLE historial_precio_plato (
    id_historial     SERIAL PRIMARY KEY,
    id_plato         INT NOT NULL REFERENCES plato (id_plato) ON DELETE CASCADE,
    id_usuario       INT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    precio_anterior  NUMERIC(10,2) NOT NULL,
    precio_nuevo     NUMERIC(10,2) NOT NULL,
    fecha            TIMESTAMP NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- COMENTARIO
-- visible: permite al administrador moderar (OE-5, RF-09)
-- ---------------------------------------------------------------------
CREATE TABLE comentario (
    id_comentario   SERIAL PRIMARY KEY,                                    -- RN-01
    id_usuario      INT NOT NULL REFERENCES usuario (id_usuario)
                    ON DELETE RESTRICT,                                    -- RN-10
    id_restaurante  INT NOT NULL REFERENCES restaurante (id_restaurante)
                    ON DELETE RESTRICT,                                    -- RN-10, RN-12
    texto           TEXT NOT NULL,
    fecha           TIMESTAMP NOT NULL DEFAULT now(),
    visible         BOOLEAN NOT NULL DEFAULT true
);

-- ---------------------------------------------------------------------
-- CALIFICACIÓN DEL RESTAURANTE (cuatro criterios)
-- ---------------------------------------------------------------------
CREATE TABLE calificacion_restaurante (
    id_calificacion_restaurante SERIAL PRIMARY KEY,                        -- RN-01
    id_usuario        INT NOT NULL REFERENCES usuario (id_usuario)
                      ON DELETE RESTRICT,                                  -- RN-10
    id_restaurante    INT NOT NULL REFERENCES restaurante (id_restaurante)
                      ON DELETE RESTRICT,                                  -- RN-10, RN-12
    fecha             DATE NOT NULL DEFAULT CURRENT_DATE,
    sabor             SMALLINT NOT NULL CONSTRAINT ck_calrest_sabor
                      CHECK (sabor BETWEEN 1 AND 5),                       -- RN-08
    atencion_cliente  SMALLINT NOT NULL CONSTRAINT ck_calrest_atencion
                      CHECK (atencion_cliente BETWEEN 1 AND 5),            -- RN-08
    ambiente          SMALLINT NOT NULL CONSTRAINT ck_calrest_ambiente
                      CHECK (ambiente BETWEEN 1 AND 5),                    -- RN-08
    limpieza          SMALLINT NOT NULL CONSTRAINT ck_calrest_limpieza
                      CHECK (limpieza BETWEEN 1 AND 5),                    -- RN-08
    -- AJUSTE respecto a la Entrega 1 (ver documento): una calificación por usuario y
    -- restaurante; para cambiarla se usa RF-18 (modificar). Cumple OE-5 "sin duplicados".
    CONSTRAINT uq_calrest_usuario_rest UNIQUE (id_usuario, id_restaurante)
);

-- ---------------------------------------------------------------------
-- CALIFICACIÓN DEL PLATO
-- ---------------------------------------------------------------------
CREATE TABLE calificacion_plato (
    id_calificacion_plato SERIAL PRIMARY KEY,                              -- RN-01
    id_usuario   INT NOT NULL REFERENCES usuario (id_usuario)
                 ON DELETE RESTRICT,                                       -- RN-10
    id_plato     INT NOT NULL REFERENCES plato (id_plato)
                 ON DELETE CASCADE,                                        -- RN-10
    fecha        DATE NOT NULL DEFAULT CURRENT_DATE,
    puntuacion   SMALLINT NOT NULL CONSTRAINT ck_calplato_puntuacion
                 CHECK (puntuacion BETWEEN 1 AND 5),                       -- RN-09
    comentario   TEXT,
    CONSTRAINT uq_calplato_usuario_plato UNIQUE (id_usuario, id_plato)     -- AJUSTE (ver nota arriba)
);

-- ---------------------------------------------------------------------
-- OCASIÓN y VOTO DE OCASIÓN (tabla intermedia usuario - restaurante - ocasión)
-- ---------------------------------------------------------------------
CREATE TABLE ocasion (
    id_ocasion  SERIAL PRIMARY KEY,                                        -- RN-01
    nombre      VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE voto_ocasion (
    id_usuario      INT NOT NULL REFERENCES usuario (id_usuario) ON DELETE RESTRICT,
    id_restaurante  INT NOT NULL REFERENCES restaurante (id_restaurante) ON DELETE CASCADE,
    id_ocasion      INT NOT NULL REFERENCES ocasion (id_ocasion) ON DELETE CASCADE,
    fecha           TIMESTAMP NOT NULL DEFAULT now(),
    PRIMARY KEY (id_usuario, id_restaurante, id_ocasion)   -- un voto por usuario, restaurante y ocasión
);

-- ---------------------------------------------------------------------
-- FAVORITO (lista de favoritos / por visitar)
-- ---------------------------------------------------------------------
CREATE TABLE favorito (
    id_favorito     SERIAL PRIMARY KEY,
    id_usuario      INT NOT NULL REFERENCES usuario (id_usuario)
                    ON DELETE CASCADE,                                     -- RN-10
    id_restaurante  INT NOT NULL REFERENCES restaurante (id_restaurante)
                    ON DELETE CASCADE,                                     -- RN-10
    tipo_lista      VARCHAR(12) NOT NULL DEFAULT 'favorito'
                    CONSTRAINT ck_favorito_tipo CHECK (tipo_lista IN ('favorito', 'por_visitar')),
    fecha           TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT uq_favorito_usuario_rest UNIQUE (id_usuario, id_restaurante) -- RN-11
);

-- ---------------------------------------------------------------------
-- ÍNDICES (RNF-04: búsquedas por nombre, tipo de comida y zona < 1 s)
-- ---------------------------------------------------------------------
CREATE INDEX idx_restaurante_nombre      ON restaurante (LOWER(nombre));
CREATE INDEX idx_restaurante_tipo_comida ON restaurante (tipo_comida);
CREATE INDEX idx_restaurante_zona        ON restaurante (zona);
CREATE INDEX idx_restaurante_promedio    ON restaurante (promedio_general);
CREATE INDEX idx_plato_restaurante       ON plato (id_restaurante);
CREATE INDEX idx_comentario_restaurante  ON comentario (id_restaurante);
CREATE INDEX idx_comentario_usuario      ON comentario (id_usuario);
CREATE INDEX idx_calrest_restaurante     ON calificacion_restaurante (id_restaurante);
CREATE INDEX idx_calplato_plato          ON calificacion_plato (id_plato);
CREATE INDEX idx_voto_restaurante        ON voto_ocasion (id_restaurante, id_ocasion);
CREATE INDEX idx_historial_plato         ON historial_precio_plato (id_plato);

-- ---------------------------------------------------------------------
-- VISTA: precio promedio por plato (se calcula, no se guarda) - RF-05, RF-06
-- ---------------------------------------------------------------------
CREATE VIEW vista_restaurante_resumen AS
SELECT r.id_restaurante,
       r.nombre,
       r.tipo_comida,
       r.zona,
       r.promedio_general,
       r.total_calificaciones,
       (SELECT ROUND(AVG(p.precio), 2)
          FROM plato p
         WHERE p.id_restaurante = r.id_restaurante) AS precio_promedio_plato
FROM restaurante r;
