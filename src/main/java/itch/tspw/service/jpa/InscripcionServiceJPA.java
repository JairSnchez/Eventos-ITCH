package itch.tspw.service.jpa;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Estudiante;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.model.Usuario;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.IInscripcionService;
import itch.tspw.service.INotificacionService;
import itch.tspw.web.ReglasInscripcion;

@Service
public class InscripcionServiceJPA implements IInscripcionService {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	@Autowired
	private InscripcionRepository repoInscripcion;

	@Autowired
	private EventoRepository repoEvento;

	@Autowired
	private EstudianteRepository repoEstudiante;

	@Autowired
	private UsuarioRepository repoUsuario;

	@Autowired
	private INotificacionService notificacionService;

	@Override
	@Transactional
	public Inscripcion inscribir(Integer idEvento, Integer idEstudiante) {
		Evento evento = evento(idEvento);
		Estudiante estudiante = estudiante(idEstudiante);
		validar(evento, estudiante, null);
		return colocar(registro(evento, estudiante));
	}

	@Override
	@Transactional
	public Inscripcion solicitar(Integer idEvento, Integer idEstudiante) {
		Evento evento = evento(idEvento);
		Estudiante estudiante = estudiante(idEstudiante);
		validar(evento, estudiante, null);
		Inscripcion ins = registro(evento, estudiante);
		ins.setEstado(EstadoInscripcion.SOLICITADA);
		ins = repoInscripcion.save(ins);

		String texto = estudiante.getNombre() + " solicita inscribirse al evento \"" + evento.getTitulo() + "\".";
		Usuario organizador = evento.getOrganizadorUsuario();
		if (organizador != null) {
			enviar(organizador, "Nueva solicitud de inscripcion", texto);
		}
		repoUsuario.findByRol(RolUsuario.ADMINISTRADOR).stream()
				.filter(a -> Objects.equals(a.getEstatus(), 1))
				.forEach(a -> enviar(a, "Nueva solicitud de inscripcion", texto));
		notificar(estudiante, "Solicitud enviada",
				"Tu solicitud para el evento \"" + evento.getTitulo() + "\" espera respuesta del organizador.");
		return ins;
	}

	@Override
	@Transactional
	public Inscripcion aceptar(Integer id) {
		Inscripcion ins = solicitada(id);
		validar(ins.getEvento(), ins.getEstudiante(), ins.getId());
		ins.setFechaInscripcion(LocalDateTime.now());
		ins.setRecordatorioEnviado(false);
		return colocar(ins);
	}

	@Override
	@Transactional
	public void rechazar(Integer id) {
		Inscripcion ins = solicitada(id);
		ins.setEstado(EstadoInscripcion.RECHAZADA);
		repoInscripcion.save(ins);
		notificar(ins.getEstudiante(), "Solicitud rechazada",
				"Tu solicitud para el evento \"" + ins.getEvento().getTitulo() + "\" fue rechazada.");
	}

	@Override
	@Transactional
	public Inscripcion cancelar(Integer id) {
		Inscripcion ins = existente(id);
		if (!EstadoInscripcion.ACTIVAS.contains(ins.getEstado())) {
			throw new IllegalStateException("Ese registro ya no esta activo");
		}
		if (ins.getEvento().yaEmpezo()) {
			throw new IllegalStateException("El evento ya comenzo: ya no se puede dar de baja");
		}
		EstadoInscripcion anterior = ins.getEstado();
		ins.setEstado(EstadoInscripcion.CANCELADO);
		repoInscripcion.save(ins);
		String titulo = ins.getEvento().getTitulo();
		if (anterior == EstadoInscripcion.SOLICITADA) {
			notificar(ins.getEstudiante(), "Solicitud cancelada", "Cancelaste tu solicitud para \"" + titulo + "\".");
		} else {
			notificar(ins.getEstudiante(), "Inscripcion cancelada",
					"Tu inscripcion al evento \"" + titulo + "\" fue cancelada.");
		}
		if (anterior == EstadoInscripcion.INSCRITO) {
			promoverEspera(ins.getEvento().getId());
		}
		return ins;
	}

	@Override
	public boolean aceptaInscripciones(Evento evento) {
		return evento != null && evento.getEstado() != EstadoEvento.CANCELADO
				&& evento.getEstado() != EstadoEvento.FINALIZADO && evento.tieneHorario() && !evento.yaEmpezo();
	}

	// Reglas para inscribir, solicitar y aceptar, en este orden
	private void validar(Evento evento, Estudiante estudiante, Integer idPropio) {
		if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
			throw new IllegalStateException("No se puede inscribir a un evento " + evento.getEstado());
		}
		if (!evento.tieneHorario()) {
			throw new IllegalStateException("El evento todavia no tiene horario");
		}
		if (evento.yaEmpezo()) {
			throw new IllegalStateException("El evento ya comenzo");
		}
		Usuario usuario = estudiante.getUsuario();
		if (usuario != null && !Objects.equals(usuario.getEstatus(), 1)) {
			throw new IllegalStateException("La cuenta de esa persona esta dada de baja");
		}
		if (usuario != null && usuario.getRol() == RolUsuario.ADMINISTRADOR) {
			throw new IllegalStateException("Los administradores no se inscriben a eventos");
		}
		if (usuario != null && evento.getOrganizadorUsuario() != null
				&& usuario.getId().equals(evento.getOrganizadorUsuario().getId())) {
			throw new IllegalStateException("El organizador no se inscribe a su propio evento");
		}
		List<Inscripcion> activas = repoInscripcion.findByEstudianteIdAndEstadoIn(estudiante.getId(),
				EstadoInscripcion.ACTIVAS).stream().filter(i -> !i.getId().equals(idPropio)).toList();
		if (activas.stream().anyMatch(i -> i.getEvento().getId().equals(evento.getId()))) {
			throw new IllegalStateException("Esa persona ya esta registrada en este evento");
		}
		Evento choque = ReglasInscripcion.buscarTraslape(evento, activas);
		if (choque != null) {
			throw new IllegalStateException(ReglasInscripcion.mensajeTraslape(choque));
		}
	}

	// El registro de la persona en el evento (el anterior si lo hubo), listo para entrar de nuevo
	private Inscripcion registro(Evento evento, Estudiante estudiante) {
		Inscripcion ins = repoInscripcion.findFirstByEventoIdAndEstudianteIdOrderByIdDesc(evento.getId(), estudiante.getId())
				.orElseGet(Inscripcion::new);
		ins.setEvento(evento);
		ins.setEstudiante(estudiante);
		ins.setFechaInscripcion(LocalDateTime.now());
		ins.setRecordatorioEnviado(false);
		return ins;
	}

	// INSCRITO si hay lugar; si no, al final de la lista de espera
	private Inscripcion colocar(Inscripcion ins) {
		Evento evento = ins.getEvento();
		boolean hayCupo = evento.getCupoMaximo() == null || contarInscritos(evento.getId()) < evento.getCupoMaximo();
		ins.setEstado(hayCupo ? EstadoInscripcion.INSCRITO : EstadoInscripcion.EN_LISTA_ESPERA);
		Inscripcion guardada = repoInscripcion.save(ins);
		if (hayCupo) {
			notificar(guardada.getEstudiante(), "Inscripcion confirmada", "Quedaste inscrito a \"" + evento.getTitulo()
					+ "\": del " + evento.getFechaInicio().format(FECHA) + " al " + evento.getFechaFin().format(FECHA)
					+ ", de " + evento.getHoraInicio() + " a " + evento.getHoraFin()
					+ (evento.getEspacio() != null ? ", en " + evento.getEspacio().getNombre() : "")
					+ ". Asistencia requerida para constancia: " + evento.getPorcentajeAsistencia() + "%.");
		} else {
			notificar(guardada.getEstudiante(), "Estas en lista de espera", "El evento \"" + evento.getTitulo()
					+ "\" no tiene cupo. Tu posicion en la fila: " + posiciones(List.of(guardada)).get(guardada.getId()) + ".");
		}
		return guardada;
	}

	@Override
	@Scheduled(fixedDelay = 60_000, initialDelay = 5_000)
	@Transactional
	public void cerrarIniciados() {
		for (Inscripcion i : repoInscripcion.findByEstadoIn(
				Set.of(EstadoInscripcion.SOLICITADA, EstadoInscripcion.EN_LISTA_ESPERA))) {
			if (!i.getEvento().yaEmpezo()) {
				continue;
			}
			String titulo = "\"" + i.getEvento().getTitulo() + "\"";
			if (i.getEstado() == EstadoInscripcion.SOLICITADA) {
				i.setEstado(EstadoInscripcion.RECHAZADA);
				notificar(i.getEstudiante(), "Solicitud sin revisar",
						"El evento " + titulo + " comenzo sin que se revisara tu solicitud.");
			} else {
				i.setEstado(EstadoInscripcion.SIN_CUPO);
				notificar(i.getEstudiante(), "No alcanzaste cupo",
						"El evento " + titulo + " comenzo y seguias en lista de espera.");
			}
			repoInscripcion.save(i);
		}
	}

	@Override
	public Map<Integer, Integer> posiciones(Collection<Inscripcion> inscripciones) {
		Map<Integer, Integer> posiciones = new HashMap<>();
		inscripciones.stream()
				.filter(i -> i.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA)
				.map(i -> i.getEvento().getId())
				.distinct()
				.forEach(idEvento -> {
					int lugar = 1;
					for (Inscripcion i : repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(idEvento)) {
						if (i.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA) {
							posiciones.put(i.getId(), lugar++);
						}
					}
				});
		return posiciones;
	}

	@Override
	public Inscripcion buscarPorId(Integer id) {
		return repoInscripcion.findById(id).orElse(null);
	}

	@Override
	public List<Inscripcion> buscarPorEvento(Integer idEvento) {
		return repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(idEvento);
	}

	@Override
	public List<Inscripcion> buscarPorEstudiante(Integer idEstudiante) {
		return repoInscripcion.findByEstudianteIdOrderByFechaInscripcionDesc(idEstudiante);
	}

	@Override
	@Transactional
	public void avisar(Integer idEvento, Set<EstadoInscripcion> estados, String titulo, String mensaje) {
		repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(idEvento).stream()
				.filter(i -> estados.contains(i.getEstado()))
				.forEach(i -> notificar(i.getEstudiante(), titulo, mensaje));
	}

	@Override
	@Transactional
	public void cancelarPorEvento(Integer idEvento) {
		repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(idEvento).stream()
				.filter(i -> EstadoInscripcion.ACTIVAS.contains(i.getEstado()))
				.forEach(i -> {
					i.setEstado(EstadoInscripcion.CANCELADO);
					repoInscripcion.save(i);
					notificar(i.getEstudiante(), "Evento cancelado",
							"El evento \"" + i.getEvento().getTitulo() + "\" fue cancelado.");
				});
	}

	@Override
	@Transactional
	public void promoverEspera(Integer idEvento) {
		Evento evento = repoEvento.findById(idEvento).orElse(null);
		if (evento == null || evento.yaEmpezo() || evento.getEstado() == EstadoEvento.CANCELADO
				|| evento.getEstado() == EstadoEvento.FINALIZADO) {
			return;
		}
		long ocupados = contarInscritos(idEvento);
		for (Inscripcion i : repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(idEvento)) {
			if (evento.getCupoMaximo() != null && ocupados >= evento.getCupoMaximo()) {
				break;
			}
			if (i.getEstado() == EstadoInscripcion.EN_LISTA_ESPERA) {
				i.setEstado(EstadoInscripcion.INSCRITO);
				repoInscripcion.save(i);
				ocupados++;
				notificar(i.getEstudiante(), "Se libero un lugar! Ya estas dentro",
						"Quedaste inscrito al evento \"" + evento.getTitulo() + "\".");
			}
		}
	}

	@Override
	@Transactional
	public void rearmarRecordatorios(Integer idEvento) {
		repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(idEvento).forEach(i -> i.setRecordatorioEnviado(false));
	}

	@Override
	public long contarInscritos(Integer idEvento) {
		return repoInscripcion.countByEventoIdAndEstado(idEvento, EstadoInscripcion.INSCRITO);
	}

	@Override
	public boolean tieneParticipantes(Integer idEvento) {
		return contarInscritos(idEvento) > 0
				|| repoInscripcion.countByEventoIdAndEstado(idEvento, EstadoInscripcion.EN_LISTA_ESPERA) > 0;
	}

	private Evento evento(Integer id) {
		return repoEvento.findById(id).orElseThrow(() -> new IllegalStateException("El evento no existe"));
	}

	private Estudiante estudiante(Integer id) {
		return repoEstudiante.findById(id).orElseThrow(() -> new IllegalStateException("El participante no existe"));
	}

	private Inscripcion existente(Integer id) {
		return repoInscripcion.findById(id).orElseThrow(() -> new IllegalStateException("La inscripcion no existe"));
	}

	private Inscripcion solicitada(Integer id) {
		Inscripcion ins = existente(id);
		if (ins.getEstado() != EstadoInscripcion.SOLICITADA) {
			throw new IllegalStateException("La solicitud ya fue resuelta");
		}
		return ins;
	}

	// Solo se avisa si el participante tiene cuenta
	private void notificar(Estudiante estudiante, String titulo, String mensaje) {
		if (estudiante.getUsuario() != null) {
			enviar(estudiante.getUsuario(), titulo, mensaje);
		}
	}

	private void enviar(Usuario usuario, String titulo, String mensaje) {
		notificacionService.enviar(usuario.getId(), titulo, mensaje, TipoNotificacion.SISTEMA);
	}
}
