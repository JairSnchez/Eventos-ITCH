package itch.tspw.service.jpa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Agenda;
import itch.tspw.model.Asistencia;
import itch.tspw.model.Constancia;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.Reporte;
import itch.tspw.model.ReporteDetalle;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.TipoReporte;
import itch.tspw.model.Usuario;
import itch.tspw.repository.AgendaRepository;
import itch.tspw.repository.AsistenciaRepository;
import itch.tspw.repository.ConstanciaRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.repository.ReporteRepository;
import itch.tspw.service.IReporteService;

// Reportes (mismo modelo que el proyecto de referencia): cada tipo arma renglones con eventos, inscritos,
// personas, asistencias y constancias dentro de un rango de fechas. El organizador solo ve sus eventos.
@Service
public class ReporteServiceJPA implements IReporteService {

	private static final String SIN_TIPO = "ESTUDIANTE";

	@Autowired
	private ReporteRepository repoReporte;

	@Autowired
	private AgendaRepository repoAgenda;

	@Autowired
	private AsistenciaRepository repoAsistencia;

	@Autowired
	private InscripcionRepository repoInscripcion;

	@Autowired
	private ConstanciaRepository repoConstancia;

	@Override
	public List<Reporte> buscarReportesDe(Usuario usuario) {
		if (usuario.getRol() == RolUsuario.ADMINISTRADOR) {
			return repoReporte.findAll(Sort.by(Sort.Direction.DESC, "fechaGeneracion", "id"));
		}
		return repoReporte.findByUsuarioIdOrderByFechaGeneracionDesc(usuario.getId());
	}

	@Override
	public Reporte buscarPorId(Integer id) {
		return repoReporte.findById(id).orElse(null);
	}

	@Override
	@Transactional
	public Reporte generar(TipoReporte tipo, LocalDate desde, LocalDate hasta, String evento, String categoria,
						   String organizador, Usuario usuario) {
		return repoReporte.save(previsualizar(tipo, desde, hasta, evento, categoria, organizador, usuario));
	}

	@Override
	public Reporte previsualizar(TipoReporte tipo, LocalDate desde, LocalDate hasta, String evento, String categoria,
								 String organizador, Usuario usuario) {
		if (tipo == null) {
			throw new IllegalArgumentException("Selecciona el tipo de reporte");
		}
		if (desde == null || hasta == null) {
			throw new IllegalArgumentException("Indica el rango de fechas (desde y hasta)");
		}
		if (hasta.isBefore(desde)) {
			throw new IllegalArgumentException("La fecha final no puede ser antes que la inicial");
		}
		evento = limpiar(evento);
		categoria = limpiar(categoria);
		organizador = limpiar(organizador);
		boolean admin = usuario.getRol() == RolUsuario.ADMINISTRADOR;
		if (!admin) {
			organizador = "";
		}

		// Horarios con algun dia dentro del rango que cumplen los filtros
		List<Agenda> agendas = filtrarAgendas(desde, hasta, evento, categoria, organizador, admin, usuario);
		LocalDateTime inicio = desde.atStartOfDay();
		LocalDateTime fin = hasta.atTime(23, 59, 59);
		Set<Integer> personasDelPeriodo = new HashSet<>();

		List<ReporteDetalle> detalles;
		switch (tipo) {
			case ASISTENCIA_POR_EVENTO -> detalles = asistenciaPorEvento(agendas, desde, hasta, personasDelPeriodo);
			case PARTICIPACION_POR_CATEGORIA -> detalles = participacionPorCategoria(agendas, desde, hasta, personasDelPeriodo);
			case EVENTOS_POR_ESTADO -> detalles = eventosPorEstado(agendas, desde, hasta, personasDelPeriodo);
			default -> detalles = participacionPorTipoUsuario(agendas, desde, hasta, personasDelPeriodo);
		}

		Reporte r = new Reporte();
		r.setTipoReporte(tipo);
		r.setFechaDesde(desde);
		r.setFechaHasta(hasta);
		r.setFiltroEvento(evento);
		r.setFiltroCategoria(categoria);
		r.setFiltroOrganizador(organizador);
		r.setParametrosFiltro(describirFiltros(desde, hasta, evento, categoria, organizador, usuario));
		r.setFechaGeneracion(LocalDateTime.now());
		r.setUsuario(usuario);
		r.setPersonasDistintas(personasDelPeriodo.size());
		for (ReporteDetalle d : detalles) {
			d.setReporte(r);
			r.getDetalles().add(d);
		}
		return r;
	}

	// ===================== 1) ASISTENCIA POR EVENTO =====================
	// Un renglon por evento: inscritos, personas que asistieron, asistencias y constancias
	private List<ReporteDetalle> asistenciaPorEvento(List<Agenda> agendas, LocalDate desde, LocalDate hasta,
													 Set<Integer> personasDelPeriodo) {
		Map<Integer, ReporteDetalle> renglones = new LinkedHashMap<>();
		for (Agenda agenda : agendas) {
			Evento evento = agenda.getEvento();
			if (renglones.containsKey(evento.getId())) {
				continue;
			}
			ReporteDetalle detalle = new ReporteDetalle(evento.getTitulo());
			detalle.setDescripcion(formatoFecha(agenda.getFecha()) + " - " + formatoFecha(agenda.getFechaFinEfectiva())
					+ " · " + nombreOrganizador(evento));
			sumarEvento(detalle, evento, desde, hasta, personasDelPeriodo);
			renglones.put(evento.getId(), detalle);
		}
		return new LinkedList<>(renglones.values());
	}

	// ===================== 2) PARTICIPACION POR CATEGORIA =====================
	private List<ReporteDetalle> participacionPorCategoria(List<Agenda> agendas, LocalDate desde, LocalDate hasta,
														   Set<Integer> personasDelPeriodo) {
		Map<String, ReporteDetalle> renglones = new LinkedHashMap<>();
		for (Evento evento : eventosSinRepetir(agendas)) {
			String categoria = evento.getCategoria() != null ? evento.getCategoria().getNombre() : "Sin categoria";
			sumarEvento(renglon(renglones, categoria), evento, desde, hasta, personasDelPeriodo);
		}
		return new LinkedList<>(renglones.values());
	}

	// ===================== 3) EVENTOS POR ESTADO =====================
	// Un renglon por cada estado aunque no tenga eventos (asi se ve que hay 0 cancelados, por ejemplo)
	private List<ReporteDetalle> eventosPorEstado(List<Agenda> agendas, LocalDate desde, LocalDate hasta,
												  Set<Integer> personasDelPeriodo) {
		Map<String, ReporteDetalle> renglones = new LinkedHashMap<>();
		for (EstadoEvento estado : EstadoEvento.values()) {
			renglon(renglones, etiquetaEstado(estado));
		}
		for (Evento evento : eventosSinRepetir(agendas)) {
			sumarEvento(renglon(renglones, etiquetaEstado(evento.getEstado())), evento, desde, hasta, personasDelPeriodo);
		}
		return new LinkedList<>(renglones.values());
	}

	// ===================== 4) PARTICIPACION POR TIPO DE USUARIO =====================
	// Cada inscripcion, asistencia y constancia se suma al renglon del tipo de la persona
	private List<ReporteDetalle> participacionPorTipoUsuario(List<Agenda> agendas, LocalDate desde, LocalDate hasta,
															 Set<Integer> personasDelPeriodo) {
		Map<String, ReporteDetalle> renglones = new LinkedHashMap<>();
		for (Evento evento : eventosSinRepetir(agendas)) {
			for (Inscripcion ins : inscritos(evento)) {
				renglon(renglones, tipoDe(ins.getEstudiante())).setInscritos(
						renglon(renglones, tipoDe(ins.getEstudiante())).getInscritos() + 1);
			}
			Set<Integer> personasDelEvento = new HashSet<>();
			for (Asistencia a : asistenciasEnRango(evento, desde, hasta)) {
				ReporteDetalle detalle = renglon(renglones, tipoDe(a.getEstudiante()));
				detalle.setAsistencias(detalle.getAsistencias() + 1);
				if (personasDelEvento.add(a.getEstudiante().getId())) {
					detalle.setPersonas(detalle.getPersonas() + 1);
				}
				personasDelPeriodo.add(a.getEstudiante().getId());
			}
			for (Constancia c : repoConstancia.findByEventoId(evento.getId())) {
				ReporteDetalle detalle = renglon(renglones, tipoDe(c.getEstudiante()));
				detalle.setConstancias(detalle.getConstancias() + 1);
			}
		}
		return new LinkedList<>(renglones.values());
	}

	// ===================== METODOS DE APOYO =====================

	// Suma al renglon lo de UN evento
	private void sumarEvento(ReporteDetalle detalle, Evento evento, LocalDate desde, LocalDate hasta,
							 Set<Integer> personasDelPeriodo) {
		detalle.setEventos(detalle.getEventos() + 1);
		detalle.setInscritos(detalle.getInscritos() + inscritos(evento).size());
		Set<Integer> personasDelEvento = new HashSet<>();
		List<Asistencia> asistencias = asistenciasEnRango(evento, desde, hasta);
		detalle.setAsistencias(detalle.getAsistencias() + asistencias.size());
		for (Asistencia a : asistencias) {
			personasDelEvento.add(a.getEstudiante().getId());
			personasDelPeriodo.add(a.getEstudiante().getId());
		}
		detalle.setPersonas(detalle.getPersonas() + personasDelEvento.size());
		detalle.setConstancias(detalle.getConstancias() + repoConstancia.findByEventoId(evento.getId()).size());
	}

	// Horarios que se cruzan con el rango y cumplen los filtros de evento, categoria y organizador
	private List<Agenda> filtrarAgendas(LocalDate desde, LocalDate hasta, String evento, String categoria,
										String organizador, boolean admin, Usuario usuario) {
		return repoAgenda.findAll().stream()
				.filter(a -> a.getFecha() != null && !a.getFecha().isAfter(hasta)
						&& !a.getFechaFinEfectiva().isBefore(desde))
				.filter(a -> contiene(a.getEvento().getTitulo(), evento))
				.filter(a -> a.getEvento().getCategoria() == null
						? categoria.isEmpty() : contiene(a.getEvento().getCategoria().getNombre(), categoria))
				.filter(a -> admin
						? contiene(nombreOrganizador(a.getEvento()), organizador)
						: a.getEvento().getOrganizadorUsuario() != null
							&& a.getEvento().getOrganizadorUsuario().getId().equals(usuario.getId()))
				.sorted((x, y) -> x.getFecha().compareTo(y.getFecha()))
				.toList();
	}

	private List<Asistencia> asistenciasEnRango(Evento evento, LocalDate desde, LocalDate hasta) {
		return repoAsistencia.findByEventoId(evento.getId()).stream()
				.filter(a -> Boolean.TRUE.equals(a.getAsistio()))
				.filter(a -> {
					LocalDate dia = a.getFecha() != null ? a.getFecha() : a.getFechaHoraEntrada().toLocalDate();
					return !dia.isBefore(desde) && !dia.isAfter(hasta);
				})
				.toList();
	}

	private List<Inscripcion> inscritos(Evento evento) {
		return repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(evento.getId()).stream()
				.filter(i -> i.getEstado() == EstadoInscripcion.INSCRITO)
				.toList();
	}

	// Los eventos de la lista de horarios, sin repetir ninguno
	private List<Evento> eventosSinRepetir(List<Agenda> agendas) {
		Map<Integer, Evento> unicos = new LinkedHashMap<>();
		for (Agenda a : agendas) {
			unicos.putIfAbsent(a.getEvento().getId(), a.getEvento());
		}
		return new ArrayList<>(unicos.values());
	}

	// Regresa el renglon con ese nombre; si todavia no existe, lo crea
	private ReporteDetalle renglon(Map<String, ReporteDetalle> renglones, String nombre) {
		return renglones.computeIfAbsent(nombre, ReporteDetalle::new);
	}

	private String tipoDe(Object estudiante) {
		itch.tspw.model.Estudiante e = (itch.tspw.model.Estudiante) estudiante;
		return e.getUsuario() != null ? e.getUsuario().getRol().name() : SIN_TIPO;
	}

	private String etiquetaEstado(EstadoEvento estado) {
		return estado.name().replace("_", " ");
	}

	private String nombreOrganizador(Evento e) {
		return e.getOrganizadorUsuario() != null ? e.getOrganizadorUsuario().getNombreCompleto() : "Sin organizador";
	}

	private static boolean contiene(String texto, String buscado) {
		if (buscado == null || buscado.isEmpty()) {
			return true;
		}
		return texto != null && texto.toLowerCase(Locale.ROOT).contains(buscado.toLowerCase(Locale.ROOT));
	}

	private static String formatoFecha(LocalDate f) {
		return f == null ? "" : String.format("%02d/%02d/%d", f.getDayOfMonth(), f.getMonthValue(), f.getYear());
	}

	// null o con espacios -> texto limpio ("" si no se escribio nada)
	private String limpiar(String texto) {
		return texto == null ? "" : texto.trim();
	}

	// "Del 01/11/2026 al 20/11/2026, evento contiene "taller" (todos los organizadores)"
	private String describirFiltros(LocalDate desde, LocalDate hasta, String evento, String categoria,
									String organizador, Usuario usuario) {
		StringBuilder texto = new StringBuilder("Del " + formatoFecha(desde) + " al " + formatoFecha(hasta));
		if (!evento.isEmpty()) {
			texto.append(", evento contiene \"").append(evento).append("\"");
		}
		if (!categoria.isEmpty()) {
			texto.append(", categoria contiene \"").append(categoria).append("\"");
		}
		if (!organizador.isEmpty()) {
			texto.append(", organizador contiene \"").append(organizador).append("\"");
		}
		if (usuario.getRol() == RolUsuario.ADMINISTRADOR) {
			return texto + " (todos los organizadores)";
		}
		return texto + " (eventos de " + usuario.getNombreCompleto() + ")";
	}
}
