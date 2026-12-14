package itch.tspw.web;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;

// Choque de horario: nadie puede tener registros activos en dos eventos que comparten algun dia y se
// enciman en las horas (la misma regla que usa la agenda para los espacios).
public final class ReglasInscripcion {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private ReglasInscripcion() {
	}

	// Primer evento de "activas" que choca con "nuevo", o null si no hay choque
	public static Evento buscarTraslape(Evento nuevo, List<Inscripcion> activas) {
		return activas.stream()
				.map(Inscripcion::getEvento)
				.filter(otro -> otro != null && !Objects.equals(otro.getId(), nuevo.getId())
						&& otro.getEstado() != EstadoEvento.CANCELADO)
				.filter(otro -> chocan(nuevo, otro))
				.findFirst().orElse(null);
	}

	public static boolean chocan(Evento a, Evento b) {
		if (!a.tieneHorario() || !b.tieneHorario()) {
			return false;
		}
		boolean horas = a.getHoraInicio().isBefore(b.getHoraFin()) && b.getHoraInicio().isBefore(a.getHoraFin());
		if (!horas) {
			return false;
		}
		List<LocalDate> dias = DiasEvento.dias(b);
		return DiasEvento.dias(a).stream().anyMatch(dias::contains);
	}

	public static String mensajeTraslape(Evento choque) {
		return "El horario choca con \"" + choque.getTitulo() + "\" (del " + choque.getFechaInicio().format(FECHA) + " al "
				+ choque.getFechaFin().format(FECHA) + ", de " + choque.getHoraInicio() + " a " + choque.getHoraFin()
				+ "), donde ya hay un registro activo.";
	}
}
