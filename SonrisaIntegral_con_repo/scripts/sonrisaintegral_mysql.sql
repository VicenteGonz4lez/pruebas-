-- =====================================================================
-- Sonrisa Integral - Base de datos (MariaDB de XAMPP / MySQL)
-- Clínica Odontológica Sonrisa Integral
-- Crea la base de datos sonrisaintegral, sus tablas y los datos iniciales.
-- Ejecuta el script completo en phpMyAdmin (pestaña SQL) o en la consola.
-- =====================================================================

SET NAMES utf8mb4;

DROP DATABASE IF EXISTS sonrisaintegral;
CREATE DATABASE sonrisaintegral CHARACTER SET utf8mb4 COLLATE utf8mb4_spanish_ci;
USE sonrisaintegral;

-- ---------------------------------------------------------------------
-- Pacientes: entidad relacionada con las atenciones (1:N).
-- Un paciente puede tener varias atenciones; cada atención pertenece a uno.
-- ---------------------------------------------------------------------
CREATE TABLE paciente (
    rut               VARCHAR(12) NOT NULL,
    nombres           VARCHAR(50) NOT NULL,
    apellido_paterno  VARCHAR(50) NOT NULL,
    apellido_materno  VARCHAR(50) NULL,     -- opcional
    telefono          CHAR(9)     NOT NULL,
    CONSTRAINT pk_paciente PRIMARY KEY (rut),
    CONSTRAINT ck_paciente_telefono CHECK (telefono REGEXP '^[0-9]{9}$')
);

-- ---------------------------------------------------------------------
-- Catálogo de tipos de atención.
-- 1 = Limpieza / Profilaxis, 2 = Endodoncia / Restauración.
-- ---------------------------------------------------------------------
CREATE TABLE tipo_atencion (
    id_tipo      INT         NOT NULL,
    descripcion  VARCHAR(40) NOT NULL,
    CONSTRAINT pk_tipo_atencion PRIMARY KEY (id_tipo),
    CONSTRAINT uq_tipo_atencion_descripcion UNIQUE (descripcion)
);

-- ---------------------------------------------------------------------
-- Catálogo de estados, en el orden de la ficha:
-- Agendada, En atención, Alta clínica y Cerrada.
-- ---------------------------------------------------------------------
CREATE TABLE estado_atencion (
    id_estado    INT         NOT NULL,
    descripcion  VARCHAR(20) NOT NULL,
    CONSTRAINT pk_estado_atencion PRIMARY KEY (id_estado),
    CONSTRAINT uq_estado_atencion_descripcion UNIQUE (descripcion)
);

-- ---------------------------------------------------------------------
-- Atenciones odontológicas.
-- Una sola tabla guarda toda la jerarquía (single table inheritance):
--   comunes: id_atencion, fecha_atencion, profesional, id_estado, rut_paciente
--   Limpieza: cuadrantes, aplica_fluor (NULL en Endodoncia)
--   Endodoncia: conductos, radiografia_periapical (NULL en Limpieza)
-- id_tipo es el discriminador que indica qué subclase crear al leer.
--
-- id_atencion es AUTO_INCREMENT: la base de datos lo genera al insertar.
-- La aplicación lo muestra con el formato del código de atención: ODO- y
-- cuatro dígitos (id 1024 -> ODO-1024), por eso su valor debe estar entre
-- 1 y 9999. MariaDB/MySQL no permiten CHECK sobre una columna AUTO_INCREMENT,
-- así que ese rango lo valida Java (Atencion.setId y AtencionJdbcDAO).
-- El id solo se modifica desde la opción Editar de la aplicación.
-- ---------------------------------------------------------------------
CREATE TABLE atencion (
    id_atencion             INT UNSIGNED NOT NULL AUTO_INCREMENT,
    rut_paciente            VARCHAR(12)  NOT NULL,
    id_tipo                 INT          NOT NULL,
    fecha_atencion          DATE         NOT NULL,
    profesional             VARCHAR(100) NOT NULL,
    id_estado               INT          NOT NULL,
    cuadrantes              INT          NULL,
    aplica_fluor            BOOLEAN      NULL,
    conductos               INT          NULL,
    radiografia_periapical  BOOLEAN      NULL,
    CONSTRAINT pk_atencion PRIMARY KEY (id_atencion),
    CONSTRAINT fk_atencion_paciente FOREIGN KEY (rut_paciente)
        REFERENCES paciente (rut),
    CONSTRAINT fk_atencion_tipo FOREIGN KEY (id_tipo)
        REFERENCES tipo_atencion (id_tipo),
    CONSTRAINT fk_atencion_estado FOREIGN KEY (id_estado)
        REFERENCES estado_atencion (id_estado),
    CONSTRAINT ck_atencion_cuadrantes CHECK (cuadrantes IS NULL OR cuadrantes BETWEEN 1 AND 4),
    CONSTRAINT ck_atencion_conductos CHECK (conductos IS NULL OR conductos BETWEEN 1 AND 6),
    -- Los datos propios deben corresponder al tipo de atención.
    CONSTRAINT ck_atencion_tipo_datos CHECK (
        (id_tipo = 1 AND cuadrantes IS NOT NULL AND aplica_fluor IS NOT NULL
            AND conductos IS NULL AND radiografia_periapical IS NULL)
        OR
        (id_tipo = 2 AND conductos IS NOT NULL AND radiografia_periapical IS NOT NULL
            AND cuadrantes IS NULL AND aplica_fluor IS NULL)
    )
) AUTO_INCREMENT = 1000;

-- ---------------------------------------------------------------------
-- Datos iniciales de los catálogos.
-- ---------------------------------------------------------------------
INSERT INTO tipo_atencion (id_tipo, descripcion) VALUES (1, 'Limpieza / Profilaxis');
INSERT INTO tipo_atencion (id_tipo, descripcion) VALUES (2, 'Endodoncia / Restauración');

INSERT INTO estado_atencion (id_estado, descripcion) VALUES (1, 'Agendada');
INSERT INTO estado_atencion (id_estado, descripcion) VALUES (2, 'En atención');
INSERT INTO estado_atencion (id_estado, descripcion) VALUES (3, 'Alta clínica');
INSERT INTO estado_atencion (id_estado, descripcion) VALUES (4, 'Cerrada');

-- ---------------------------------------------------------------------
-- Pacientes de ejemplo.
-- ---------------------------------------------------------------------
INSERT INTO paciente (rut, nombres, apellido_paterno, apellido_materno, telefono)
    VALUES ('12345678-9', 'María', 'González', 'Pérez', '987654321');
INSERT INTO paciente (rut, nombres, apellido_paterno, apellido_materno, telefono)
    VALUES ('9876543-K', 'Pedro', 'Ramírez', 'Soto', '912345678');
INSERT INTO paciente (rut, nombres, apellido_paterno, apellido_materno, telefono)
    VALUES ('15678901-2', 'Camila', 'Torres', 'Díaz', '998877665');
INSERT INTO paciente (rut, nombres, apellido_paterno, apellido_materno, telefono)
    VALUES ('13456789-0', 'Jorge', 'Muñoz', 'Vera', '956781234');
INSERT INTO paciente (rut, nombres, apellido_paterno, apellido_materno, telefono)
    VALUES ('10234567-8', 'Valentina', 'Rojas', 'Silva', '933445566');

-- ---------------------------------------------------------------------
-- Atenciones de ejemplo.
-- Se indica el id explícitamente para conservar los códigos de ejemplo;
-- las atenciones nuevas registradas desde la aplicación omiten id_atencion
-- y la base de datos asigna el siguiente valor (5200 con estos datos).
-- Limpieza: $28.000 por cuadrante + $6.000 si aplica flúor.
-- Endodoncia: $55.000 + $18.000 por conducto + $12.000 si hay radiografía.
-- ODO-1024: 3 cuadrantes + flúor          = $90.000
-- ODO-2058: 2 conductos + radiografía     = $103.000
-- ODO-3071: 1 cuadrante                    = $28.000
-- ODO-4102: 4 conductos                    = $127.000
-- ODO-5199: 2 cuadrantes                   = $56.000
-- ---------------------------------------------------------------------
INSERT INTO atencion (id_atencion, rut_paciente, id_tipo, fecha_atencion, profesional,
                      id_estado, cuadrantes, aplica_fluor, conductos, radiografia_periapical)
    VALUES (1024, '12345678-9', 1, '2026-11-10', 'Dra. Camila Rojas',
            3, 3, TRUE, NULL, NULL);
INSERT INTO atencion (id_atencion, rut_paciente, id_tipo, fecha_atencion, profesional,
                      id_estado, cuadrantes, aplica_fluor, conductos, radiografia_periapical)
    VALUES (2058, '9876543-K', 2, '2026-11-12', 'Dr. Felipe Herrera',
            2, NULL, NULL, 2, TRUE);
INSERT INTO atencion (id_atencion, rut_paciente, id_tipo, fecha_atencion, profesional,
                      id_estado, cuadrantes, aplica_fluor, conductos, radiografia_periapical)
    VALUES (3071, '15678901-2', 1, '2026-12-01', 'Dra. Camila Rojas',
            1, 1, FALSE, NULL, NULL);
INSERT INTO atencion (id_atencion, rut_paciente, id_tipo, fecha_atencion, profesional,
                      id_estado, cuadrantes, aplica_fluor, conductos, radiografia_periapical)
    VALUES (4102, '13456789-0', 2, '2026-10-05', 'Dr. Felipe Herrera',
            4, NULL, NULL, 4, FALSE);
INSERT INTO atencion (id_atencion, rut_paciente, id_tipo, fecha_atencion, profesional,
                      id_estado, cuadrantes, aplica_fluor, conductos, radiografia_periapical)
    VALUES (5199, '10234567-8', 1, '2026-11-20', 'Dra. Paula Méndez',
            3, 2, FALSE, NULL, NULL);
