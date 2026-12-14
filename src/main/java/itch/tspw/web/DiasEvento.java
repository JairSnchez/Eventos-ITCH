package itch.tspw.web;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import itch.tspw.model.Evento;

// Dias efectivos de un evento: de fechaInicio a fechaFin, sin sabados ni domingos salvo autorizacion.
// Solo esos dias tienen QR, pase de lista y cuentan para la constancia.
public final class DiasEvento {

	private DiasEvento() {
	}

	public static List<LocalDate> efectivos(LocalDate inicio, LocalDate fin, boolean finDeSemana) {
		List<LocalDate> dias = new ArrayList<>();
		if (inicio == null || fin == null) {
			return dias;
		}
		for (LocalDate d = inicio; !d.isAfter(fin); d = d.plusDays(1)) {
			if (finDeSemana || !ReglasAgenda.esFinDeSemana(d)) {
				dias.add(d);
			}
		}
		return dias;
	}

	// Vacio si el evento no tiene fechas
	public static List<LocalDate> dias(Evento evento) {
		return efectivos(evento.getFechaInicio(), evento.getFechaFin(), evento.getFinDeSemana());
	}

	public static boolean esDiaDelEvento(Evento evento, LocalDate fecha) {
		return fecha != null && dias(evento).contains(fecha);
	}

	// Dias minimos de asistencia: el porcentaje del evento redondeado hacia arriba
	public static int diasRequeridos(int totalDias, int porcentaje) {
		return (totalDias * porcentaje + 99) / 100;
	}

	public static int diasRequeridos(Evento evento) {
		return diasRequeridos(dias(evento).size(), evento.getPorcentajeAsistencia());
	}
}
