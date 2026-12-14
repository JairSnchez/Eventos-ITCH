-- Base de datos del microservicio ms-eventos
CREATE DATABASE IF NOT EXISTS db_eventos CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE db_eventos;
SET NAMES utf8mb4;

CREATE TABLE categoria (
  id          INT AUTO_INCREMENT,
  nombre      VARCHAR(80) NOT NULL,
  descripcion VARCHAR(255),
  CONSTRAINT pk_categoria PRIMARY KEY (id),
  CONSTRAINT uk_categoria_nombre UNIQUE (nombre)
);

CREATE TABLE espacio (
  id          INT AUTO_INCREMENT,
  nombre      VARCHAR(120) NOT NULL,
  capacidad   INT NOT NULL,
  alAireLibre BIT(1) NOT NULL DEFAULT b'0',
  CONSTRAINT pk_espacio PRIMARY KEY (id),
  CONSTRAINT uk_espacio_nombre UNIQUE (nombre)
);

CREATE TABLE evento (
  id            INT AUTO_INCREMENT,
  titulo        VARCHAR(150) NOT NULL,
  descripcion   VARCHAR(500),
  idCategoria   INT NOT NULL,
  idEspacio     INT NOT NULL,
  idOrganizador INT NOT NULL COMMENT 'usuario.id en db_usuarios (sin llave foránea entre bases)',
  fechaInicio   DATE NOT NULL,
  fechaFin      DATE NOT NULL,
  horaInicio    TIME(6) NOT NULL,
  horaFin       TIME(6) NOT NULL,
  cupo          INT NOT NULL,
  estado        ENUM('CANCELADO','PROGRAMADO') NOT NULL,
  CONSTRAINT pk_evento PRIMARY KEY (id),
  CONSTRAINT fk_evento_categoria FOREIGN KEY (idCategoria) REFERENCES categoria (id),
  CONSTRAINT fk_evento_espacio FOREIGN KEY (idEspacio) REFERENCES espacio (id)
);
