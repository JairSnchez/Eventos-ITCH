package itch.tspw.service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import itch.tspw.model.Asistencia;
import itch.tspw.model.Evento;
import itch.tspw.model.MetodoValidacion;

// Las reglas que se incumplen se avisan con IllegalStateException
public interface IAsistenciaService {

	// Resumen de un participante en un evento donde esta inscrito
	record Historial(Evento evento, List<LocalDate> dias, int asistidos, int minimo, boolean cumple,
					 List<Asistencia> entradas) {
	}

	// Registra la entrada de HOY: evento abierto, dia efectivo, desde 30 minutos antes hasta la hora de fin
	Asistencia registrar(Integer idInscripcion, MetodoValidacion metodo);

	// Solo administrador: captura un dia pasado con la hora de inicio de ese dia
	Asistencia registrarDiaPasado(Integer idInscripcion, LocalDate fecha);

	// Pase de lista: registra a los marcados que todavia no tengan ese dia. Devuelve cuantos registro
	int registrarLista(Evento evento, LocalDate fecha, Collection<Integer> idsInscripcion);

	// Si en este momento se puede registrar asistencia
	boolean abierta(Evento evento);

	void alternarAsistio(Integer idAsistencia);

	void eliminar(Integer idAsistencia);

	// Dias efectivos del evento a los que asistio
	int diasAsistidos(Evento evento, Integer idInscripcion);

	// Dias minimos para la constancia (al menos uno)
	int minimo(Evento evento);

	boolean cumpleConstancia(Evento evento, Integer idInscripcion);

	List<Historial> historial(Integer idEstudiante);

	List<Asistencia> buscarPorEvento(Integer idEvento);
}
