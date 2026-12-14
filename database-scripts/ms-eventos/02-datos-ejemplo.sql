-- Datos de ejemplo (sin datos personales). Las fechas son relativas al día en que se ejecuta.
USE db_eventos;
SET NAMES utf8mb4;
INSERT INTO categoria (nombre, descripcion) VALUES
  ('Académico', 'Conferencias, talleres y concursos'),
  ('Deportivo', 'Torneos y actividades físicas'),
  ('Cultural', 'Arte, música y tradiciones');
INSERT INTO espacio (nombre, capacidad, alAireLibre) VALUES
  ('Auditorio', 200, b'0'),
  ('Cancha de usos múltiples', 150, b'1'),
  ('Laboratorio de Cómputo 2', 40, b'0');
-- idOrganizador = 1 es la cuenta admin que ms-usuarios crea al arrancar
INSERT INTO evento (titulo, descripcion, idCategoria, idEspacio, idOrganizador, fechaInicio, fechaFin, horaInicio, horaFin, cupo, estado) VALUES
  ('Luchas de boxeo', 'Exhibición deportiva al aire libre', 2, 2, 1, CURDATE(), DATE_ADD(CURDATE(), INTERVAL 2 DAY), '10:00', '13:00', 50, 'PROGRAMADO'),
  ('Torneo de Programación', 'Concurso por equipos', 1, 3, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 2 DAY), '09:00', '12:00', 38, 'PROGRAMADO');
