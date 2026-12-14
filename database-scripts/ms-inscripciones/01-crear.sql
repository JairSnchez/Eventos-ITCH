-- Base de datos del microservicio ms-inscripciones
CREATE DATABASE IF NOT EXISTS db_inscripciones CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE db_inscripciones;
SET NAMES utf8mb4;

CREATE TABLE inscripcion (
  id            INT AUTO_INCREMENT,
  idEvento      INT NOT NULL COMMENT 'evento.id en db_eventos',
  idUsuario     INT NOT NULL COMMENT 'usuario.id en db_usuarios',
  nombreUsuario VARCHAR(150) NOT NULL,
  estado        ENUM('CANCELADA','EN_LISTA_ESPERA','INSCRITO') NOT NULL,
  codigo        VARCHAR(36) NOT NULL,
  fecha         DATETIME(6) NOT NULL,
  CONSTRAINT pk_inscripcion PRIMARY KEY (id),
  CONSTRAINT uk_inscripcion UNIQUE (idEvento, idUsuario),
  CONSTRAINT uk_inscripcion_codigo UNIQUE (codigo)
);

CREATE TABLE asistencia (
  id            INT AUTO_INCREMENT,
  idInscripcion INT NOT NULL,
  fecha         DATE NOT NULL,
  hora          TIME(6) NOT NULL,
  CONSTRAINT pk_asistencia PRIMARY KEY (id),
  CONSTRAINT uk_asistencia_dia UNIQUE (idInscripcion, fecha),
  CONSTRAINT fk_asistencia_inscripcion FOREIGN KEY (idInscripcion) REFERENCES inscripcion (id)
);

CREATE TABLE constancia (
  id            INT AUTO_INCREMENT,
  idInscripcion INT NOT NULL,
  folio         VARCHAR(60) NOT NULL,
  tituloEvento  VARCHAR(150) NOT NULL,
  emitida       DATETIME(6) NOT NULL,
  CONSTRAINT pk_constancia PRIMARY KEY (id),
  CONSTRAINT uk_constancia_inscripcion UNIQUE (idInscripcion),
  CONSTRAINT uk_constancia_folio UNIQUE (folio),
  CONSTRAINT fk_constancia_inscripcion FOREIGN KEY (idInscripcion) REFERENCES inscripcion (id)
);
