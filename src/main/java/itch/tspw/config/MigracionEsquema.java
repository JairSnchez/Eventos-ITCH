package itch.tspw.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// Cambios de esquema que ddl-auto=update no hace solo (ampliar columnas y ENUM).
// Cada paso revisa primero la base, asi que es seguro ejecutarlo en cada arranque.
@Component
@Order(1)
public class MigracionEsquema implements ApplicationRunner {

	@Autowired
	private JdbcTemplate jdbc;

	@Override
	public void run(ApplicationArguments args) {
		// RFC de persona fisica: 13 caracteres
		if (longitud("usuario", "rfc") < 13) {
			jdbc.execute("ALTER TABLE usuario MODIFY rfc VARCHAR(13)");
		}
		// Los ENUM de MySQL no admiten valores nuevos: se pasan a texto
		aTexto("espacio", "tipo", "VARCHAR(20) NULL");
		aTexto("inscripcion", "estado", "VARCHAR(20) NOT NULL");
		aTexto("solicitud_inscripcion", "estado", "VARCHAR(20) NOT NULL");

		// La agenda es la fuente de las fechas: se copian a los eventos antiguos que no las tenian
		jdbc.update("UPDATE evento e JOIN agenda a ON a.idEvento = e.id AND a.id = (SELECT MAX(a2.id) FROM agenda a2 "
				+ "WHERE a2.idEvento = e.id AND a2.estadoDisponibilidad <> 'CANCELADO') "
				+ "SET e.fechaInicio = a.fecha, e.fechaFin = COALESCE(a.fechaFin, a.fecha), "
				+ "e.horaInicio = a.horaInicio, e.horaFin = a.horaFin WHERE e.fechaInicio IS NULL");
	}

	private void aTexto(String tabla, String columna, String definicion) {
		Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() "
				+ "AND table_name = ? AND column_name = ? AND data_type = 'enum'", Integer.class, tabla, columna);
		if (n != null && n > 0) {
			jdbc.execute("ALTER TABLE " + tabla + " MODIFY " + columna + " " + definicion);
		}
	}

	private int longitud(String tabla, String columna) {
		Integer n = jdbc.queryForObject("SELECT COALESCE(MAX(character_maximum_length), 0) FROM information_schema.columns "
				+ "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?", Integer.class, tabla, columna);
		return n == null ? 0 : n;
	}
}
