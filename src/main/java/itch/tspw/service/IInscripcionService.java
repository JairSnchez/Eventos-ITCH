package itch.tspw.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;

// Inscripciones y solicitudes: un registro por persona y evento, que se reutiliza.
// Las reglas que no se cumplen lanzan IllegalStateException con el motivo.
public interface IInscripcionService {

	// Directa: INSCRITO si hay cupo, EN_LISTA_ESPERA si no
	Inscripcion inscribir(Integer idEvento, Integer idEstudiante);

	// Queda SOLICITADA y no aparta lugar
	Inscripcion solicitar(Integer idEvento, Integer idEstudiante);

	// Acepta una solicitud: entra con la hora de aceptacion
	Inscripcion aceptar(Integer id);

	void rechazar(Integer id);

	// Darse de baja (o cancelar la solicitud). Solo registros activos y antes de que empiece el evento
	Inscripcion cancelar(Integer id);

	boolean aceptaInscripciones(Evento evento);

	// Eventos que ya empezaron: rechaza solicitudes sin revisar y marca SIN_CUPO a la lista de espera
	void cerrarIniciados();

	// Lugar en la fila de los registros en espera (se calcula, no se guarda): idInscripcion -> posicion
	Map<Integer, Integer> posiciones(Collection<Inscripcion> inscripciones);

	Inscripcion buscarPorId(Integer id);

	List<Inscripcion> buscarPorEvento(Integer idEvento);

	List<Inscripcion> buscarPorEstudiante(Integer idEstudiante);

	// --- Operaciones que provoca un cambio en el evento o en su agenda

	// Avisa a quienes tienen un registro en alguno de esos estados
	void avisar(Integer idEvento, Set<EstadoInscripcion> estados, String titulo, String mensaje);

	// Evento cancelado: cancela todos los registros activos y les avisa
	void cancelarPorEvento(Integer idEvento);

	// Mete a la lista de espera, en orden, mientras haya lugar
	void promoverEspera(Integer idEvento);

	void rearmarRecordatorios(Integer idEvento);

	long contarInscritos(Integer idEvento);

	// Hay alguien inscrito o en lista de espera
	boolean tieneParticipantes(Integer idEvento);
}
