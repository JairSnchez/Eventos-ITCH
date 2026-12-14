package itch.tspw.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.RolUsuario;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.security.UsuarioPrincipal;
import itch.tspw.service.IInscripcionService;
import itch.tspw.service.IRiesgoMeteorologicoService;
import itch.tspw.web.Sesion;

// Inicio: una tarjeta por cada evento en curso o proximo, con la accion que le toca a quien lo ve
@Controller
public class HomeController {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	// accion: LOGIN, REGISTRO, ADMINISTRAR, INSCRIBIRME, SOLICITAR o CERRADO
	public record Tarjeta(Evento evento, boolean enCurso, String horario, long libres, boolean alerta,
						  EstadoInscripcion miEstado, String accion) {
	}

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private IInscripcionService inscripcionService;

	@Autowired
	private IRiesgoMeteorologicoService riesgoService;

	@GetMapping("/")
	public String inicio(Model model) {
		LocalDate hoy = LocalDate.now();
		UsuarioPrincipal yo = Sesion.actual();
		Map<Integer, EstadoInscripcion> mias = new HashMap<>();
		if (yo != null) {
			estudianteRepository.findByUsuarioId(yo.getIdUsuario()).ifPresent(est -> inscripcionRepository
					.findByEstudianteIdAndEstadoIn(est.getId(), EstadoInscripcion.ACTIVAS)
					.forEach((Inscripcion i) -> mias.put(i.getEvento().getId(), i.getEstado())));
		}
		List<Tarjeta> tarjetas = eventoRepository
				.findByEstadoNotIn(List.of(EstadoEvento.CANCELADO, EstadoEvento.FINALIZADO)).stream()
				.filter(e -> e.tieneHorario() && !e.getFechaFin().isBefore(hoy))
				.sorted(Comparator.comparing(Evento::getFechaInicio).thenComparing(Evento::getHoraInicio))
				.map(e -> tarjeta(e, yo, mias.get(e.getId())))
				.toList();
		model.addAttribute("tarjetas", tarjetas);
		return "index";
	}

	private Tarjeta tarjeta(Evento e, UsuarioPrincipal yo, EstadoInscripcion miEstado) {
		boolean abierto = inscripcionService.aceptaInscripciones(e);
		String accion;
		if (yo == null) {
			accion = abierto ? "LOGIN" : "CERRADO";
		} else if (miEstado != null) {
			accion = "REGISTRO";
		} else if (Sesion.puedeGestionar(e)) {
			accion = "ADMINISTRAR";
		} else if (!abierto) {
			accion = "CERRADO";
		} else {
			accion = yo.getRol() == RolUsuario.ESTUDIANTE ? "INSCRIBIRME" : "SOLICITAR";
		}
		long libres = Math.max(0, (e.getCupoMaximo() == null ? 0 : e.getCupoMaximo())
				- inscripcionService.contarInscritos(e.getId()));
		boolean alerta = Boolean.TRUE.equals(e.getEsAlAireLibre()) && riesgoService.tieneRiesgo(e.getId());
		return new Tarjeta(e, e.yaEmpezo(), horario(e), libres, alerta, miEstado, accion);
	}

	// Texto del horario en palabras (lo usan el inicio y la lista de eventos)
	public static String horario(Evento e) {
		String horas = ", de " + e.getHoraInicio() + " a " + e.getHoraFin();
		if (e.getFechaInicio().equals(e.getFechaFin())) {
			return "el " + e.getFechaInicio().format(FECHA) + horas;
		}
		return "del " + e.getFechaInicio().format(FECHA) + " al " + e.getFechaFin().format(FECHA)
				+ (e.getFinDeSemana() ? "" : " (sin sabados ni domingos)") + horas;
	}
}
