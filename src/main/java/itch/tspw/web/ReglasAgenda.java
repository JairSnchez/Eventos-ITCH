package itch.tspw.web;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

// Reglas de horario y fechas que comparten Eventos y Agenda.
public final class ReglasAgenda {

	public static final LocalTime HORA_MINIMA = LocalTime.of(7, 0);
	public static final LocalTime HORA_MAXIMA = LocalTime.of(21, 0);

	private ReglasAgenda() {
	}

	public static boolean esFinDeSemana(LocalDate fecha) {
		DayOfWeek dia = fecha.getDayOfWeek();
		return dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY;
	}

	// Las horas deben quedar dentro de 7:00 a 21:00 (inicio y fin incluidos)
	public static boolean dentroDeHorario(LocalTime horaInicio, LocalTime horaFin) {
		return !horaInicio.isBefore(HORA_MINIMA) && !horaFin.isAfter(HORA_MAXIMA);
	}
}
