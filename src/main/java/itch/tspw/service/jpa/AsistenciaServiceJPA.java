package itch.tspw.service.jpa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Asistencia;
import itch.tspw.model.CodigoQR;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.MetodoValidacion;
import itch.tspw.repository.AsistenciaRepository;
import itch.tspw.repository.CodigoQRRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.web.DiasEvento;

@Service
public class AsistenciaServiceJPA implements IAsistenciaService {

	private static final int MINUTOS_ANTES = 30;
	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

	@Autowired
	private AsistenciaRepository repoAsistencia;

	@Autowired
	private InscripcionRepository repoInscripcion;

	@Autowired
	private CodigoQRRepository repoCodigoQR;

	@Override
	@Transactional
	public Asistencia registrar(Integer idInscripcion, MetodoValidacion metodo) {
		Inscripcion ins = inscrita(idInscripcion);
		Evento evento = ins.getEvento();
		exigirAbierto(evento);
		LocalDate hoy = LocalDate.now();
		if (!DiasEvento.esDiaDelEvento(evento, hoy)) {
			throw new IllegalStateException("Hoy no es un dia del evento");
		}
		LocalDateTime abre = hoy.atTime(evento.getHoraInicio()).minusMinutes(MINUTOS_ANTES);
		LocalDateTime ahora = LocalDateTime.now();
		if (ahora.isBefore(abre)) {
			throw new IllegalStateException("La asistencia abre a las " + abre.format(HORA));
		}
		if (ahora.isAfter(hoy.atTime(evento.getHoraFin()))) {
			throw new IllegalStateException("La asistencia de hoy ya cerro (a las " + evento.getHoraFin() + ")");
		}
		return guardar(ins, hoy, ahora, metodo);
	}

	@Override
	@Transactional
	public Asistencia registrarDiaPasado(Integer idInscripcion, LocalDate fecha) {
		Inscripcion ins = inscrita(idInscripcion);
		Evento evento = ins.getEvento();
		if (evento.getEstado() == EstadoEvento.CANCELADO) {
			throw new IllegalStateException("El evento esta cancelado");
		}
		if (!DiasEvento.esDiaDelEvento(evento, fecha)) {
			throw new IllegalStateException("El " + fecha.format(FECHA) + " no es un dia del evento");
		}
		if (!fecha.isBefore(LocalDate.now())) {
			throw new IllegalStateException("Solo se capturan dias que ya pasaron");
		}
		return guardar(ins, fecha, fecha.atTime(evento.getHoraInicio()), MetodoValidacion.MANUAL);
	}

	@Override
	@Transactional
	public int registrarLista(Evento evento, LocalDate fecha, Collection<Integer> idsInscripcion) {
		int registrados = 0;
		for (Inscripcion ins : repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(evento.getId())) {
			if (!idsInscripcion.contains(ins.getId()) || ins.getEstado() != EstadoInscripcion.INSCRITO
					|| repoAsistencia.findByInscripcionIdAndFecha(ins.getId(), fecha).isPresent()) {
				continue;
			}
			if (fecha.equals(LocalDate.now())) {
				registrar(ins.getId(), MetodoValidacion.MANUAL);
			} else {
				registrarDiaPasado(ins.getId(), fecha);
			}
			registrados++;
		}
		return registrados;
	}

	@Override
	public boolean abierta(Evento evento) {
		if (evento == null || !evento.tieneHorario() || evento.getEstado() == EstadoEvento.CANCELADO
				|| evento.getEstado() == EstadoEvento.FINALIZADO) {
			return false;
		}
		LocalDate hoy = LocalDate.now();
		LocalDateTime ahora = LocalDateTime.now();
		return DiasEvento.esDiaDelEvento(evento, hoy)
				&& !ahora.isBefore(hoy.atTime(evento.getHoraInicio()).minusMinutes(MINUTOS_ANTES))
				&& !ahora.isAfter(hoy.atTime(evento.getHoraFin()));
	}

	@Override
	@Transactional
	public void alternarAsistio(Integer idAsistencia) {
		Asistencia a = existente(idAsistencia);
		a.setAsistio(!Boolean.TRUE.equals(a.getAsistio()));
		repoAsistencia.save(a);
	}

	@Override
	@Transactional
	public void eliminar(Integer idAsistencia) {
		Asistencia a = existente(idAsistencia);
		marcarQr(a.getInscripcion().getId(), a.getFecha(), false);
		repoAsistencia.delete(a);
	}

	@Override
	@Transactional(readOnly = true)
	public int diasAsistidos(Evento evento, Integer idInscripcion) {
		List<LocalDate> dias = DiasEvento.dias(evento);
		return (int) repoAsistencia.findByInscripcionId(idInscripcion).stream()
				.filter(a -> Boolean.TRUE.equals(a.getAsistio()))
				// Los registros antiguos no tienen dia: se toma el de su hora de entrada
				.map(a -> a.getFecha() != null ? a.getFecha() : a.getFechaHoraEntrada().toLocalDate())
				.filter(dias::contains)
				.distinct()
				.count();
	}

	@Override
	public int minimo(Evento evento) {
		return Math.max(1, DiasEvento.diasRequeridos(evento));
	}

	@Override
	@Transactional(readOnly = true)
	public boolean cumpleConstancia(Evento evento, Integer idInscripcion) {
		return diasAsistidos(evento, idInscripcion) >= minimo(evento);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Historial> historial(Integer idEstudiante) {
		return repoInscripcion.findByEstudianteIdOrderByFechaInscripcionDesc(idEstudiante).stream()
				.filter(i -> i.getEstado() == EstadoInscripcion.INSCRITO)
				.map(i -> {
					Evento ev = i.getEvento();
					List<Asistencia> entradas = repoAsistencia.findByInscripcionId(i.getId()).stream()
							.sorted(Comparator.comparing(Asistencia::getFechaHoraEntrada))
							.toList();
					return new Historial(ev, DiasEvento.dias(ev), diasAsistidos(ev, i.getId()), minimo(ev),
							cumpleConstancia(ev, i.getId()), entradas);
				})
				.toList();
	}

	@Override
	public List<Asistencia> buscarPorEvento(Integer idEvento) {
		return repoAsistencia.findByEventoId(idEvento);
	}

	private Inscripcion inscrita(Integer id) {
		Inscripcion ins = repoInscripcion.findById(id)
				.orElseThrow(() -> new IllegalStateException("La inscripcion no existe"));
		if (ins.getEstado() != EstadoInscripcion.INSCRITO) {
			throw new IllegalStateException("Solo se registra asistencia a inscripciones INSCRITAS (estado actual: "
					+ ins.getEstado() + ")");
		}
		return ins;
	}

	private void exigirAbierto(Evento evento) {
		if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
			throw new IllegalStateException("No se registra asistencia en un evento " + evento.getEstado());
		}
		if (!evento.tieneHorario()) {
			throw new IllegalStateException("El evento todavia no tiene horario");
		}
	}

	private Asistencia existente(Integer id) {
		return repoAsistencia.findById(id)
				.orElseThrow(() -> new IllegalStateException("El registro de asistencia no existe"));
	}

	// Una asistencia por persona y dia; por cualquier via deja usado el QR personal de ese dia
	private Asistencia guardar(Inscripcion ins, LocalDate fecha, LocalDateTime entrada, MetodoValidacion metodo) {
		if (repoAsistencia.findByInscripcionIdAndFecha(ins.getId(), fecha).isPresent()) {
			throw new IllegalStateException("La asistencia de " + ins.getEstudiante().getNombre() + " de ese dia ya fue registrada");
		}
		Asistencia a = new Asistencia();
		a.setInscripcion(ins);
		a.setEvento(ins.getEvento());
		a.setEstudiante(ins.getEstudiante());
		a.setFecha(fecha);
		a.setFechaHoraEntrada(entrada);
		a.setMetodoValidacion(metodo);
		a.setAsistio(true);
		a = repoAsistencia.save(a);
		marcarQr(ins.getId(), fecha, true);
		return a;
	}

	private void marcarQr(Integer idInscripcion, LocalDate fecha, boolean usado) {
		for (CodigoQR qr : repoCodigoQR.findByInscripcionId(idInscripcion)) {
			if (qr.getFechaDia() != null && qr.getFechaDia().equals(fecha)) {
				qr.setFueUsado(usado);
				repoCodigoQR.save(qr);
			}
		}
	}
}
