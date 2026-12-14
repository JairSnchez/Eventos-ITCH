package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import itch.tspw.model.Agenda;

public interface IAgendaService {

	List<Agenda> buscarTodasAgendas();

	Agenda buscarPorId(Integer id);

	List<Agenda> buscarPorFecha(LocalDate fecha);

	List<Agenda> buscarPorRangoFecha(LocalDate fechaInicio, LocalDate fechaFin);

	List<Agenda> buscarPorRangoHora(LocalTime horaInicio, LocalTime horaFin);

	List<Agenda> buscarPorNombreEventoOEspacio(String texto);

	List<Agenda> buscarPorEvento(Integer idEvento);

	// Agendas OCUPADO de un espacio con fecha de hoy en adelante (las que de verdad lo reservan)
	List<Agenda> buscarVigentesPorEspacio(Integer idEspacio);

	// Busqueda combinada: aplica a la vez todos los criterios que no sean null
	List<Agenda> buscarFiltrado(String texto, String lugar, LocalDate fecha, LocalDate fechaInicio, LocalDate fechaFin,
								 LocalTime horaInicio, LocalTime horaFin, LocalTime aLas);

	// Lista los registros OCUPADO del mismo espacio cuyo rango (fecha+hora inicio hasta fecha+hora fin)
	// se cruza con el indicado, para evitar traslape/doble reserva. idExcluir se usa al editar (puede ser null).
	List<Agenda> buscarTraslapes(Integer idEspacio, LocalDate fechaInicio, LocalTime horaInicio,
								  LocalDate fechaFin, LocalTime horaFin, boolean finDeSemana, Integer idExcluir);

	void guardarAgenda(Agenda agenda);

	void eliminarAgenda(Integer id);
}
