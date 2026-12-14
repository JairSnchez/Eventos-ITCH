package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import org.springframework.format.annotation.DateTimeFormat;

import itch.tspw.model.Agenda;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.model.Evento;

// Reglas de la agenda (un horario por evento). La agenda manda: el evento guarda una copia de sus fechas.
public interface IHorarioService {

	record DatosHorario(Integer id, Integer idEvento, Integer idEspacio,
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
			@DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
			@DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin,
			Boolean permitirFinDeSemana, EstadoDisponibilidad estadoDisponibilidad) {
	}

	// Devuelve el mensaje de exito; lanza DatosInvalidos si no cumple las reglas
	String guardar(DatosHorario datos);

	// No se permite si hay inscritos o lista de espera
	void eliminar(Agenda agenda);

	Optional<Agenda> vigente(Integer idEvento);

	// Copia al evento las fechas y horas de su horario
	void sincronizar(Evento evento);
}
