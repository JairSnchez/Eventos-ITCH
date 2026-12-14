-- Base de datos del microservicio ms-usuarios
CREATE DATABASE IF NOT EXISTS db_usuarios CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE db_usuarios;
SET NAMES utf8mb4;

CREATE TABLE usuario (
  id        INT AUTO_INCREMENT,
  nombre    VARCHAR(150) NOT NULL,
  correo    VARCHAR(150) NOT NULL,
  username  VARCHAR(60)  NOT NULL,
  password  VARCHAR(100) NOT NULL,
  rol       ENUM('ADMIN','DOCENTE','ESTUDIANTE','ORGANIZADOR') NOT NULL,
  activo    BIT(1)       NOT NULL DEFAULT b'1',
  creado    DATETIME(6)  NOT NULL,
  CONSTRAINT pk_usuario PRIMARY KEY (id),
  CONSTRAINT uk_usuario_username UNIQUE (username),
  CONSTRAINT uk_usuario_correo UNIQUE (correo)
);
