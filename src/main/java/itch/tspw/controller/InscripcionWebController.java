package itch.tspw.controller;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Estudiante;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.RolUsuario;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.IInscripcionService;
import itch.tspw.web.Busqueda;
import itch.tspw.web.Sesion;

// Pantallas de inscripciones. Las reglas de negocio viven en IInscripcionService.
@Controller
@RequestMapping("/inscripcion")
public class InscripcionWebController {

	@Autowired
	private IInscripcionService inscripcionService;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	// Cada participante: sus registros, con su posicion en la fila
	@GetMapping("/mias")
	public String mias(Model model) {
		List<Inscripcion> lista = yo() == null ? List.of() : inscripcionService.buscarPorEstudiante(yo().getId());
		model.addAttribute("listaInscripcion", lista);
		model.addAttribute("posiciones", inscripcionService.posiciones(lista));
		return "inscripcion/misInscripciones";
	}

	@PostMapping("/cancelarmia/{id}")
	public String cancelarMia(@PathVariable Integer id, RedirectAttributes attributes) {
		Inscripcion ins = inscripcionRepository.findById(id).orElse(null);
		if (ins == null || !Sesion.esDe(ins.getEstudiante().getUsuario())) {
			attributes.addFlashAttribute("error", "No puedes cancelar una inscripcion que no es tuya.");
			return "redirect:/inscripcion/mias";
		}
		try {
			inscripcionService.cancelar(id);
			attributes.addFlashAttribute("msg", "Tu registro fue cancelado.");
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/inscripcion/mias";
	}

	// Todas las inscripciones de los eventos que administro
	@GetMapping("/listar")
	public String listar(@RequestParam(required = false) String q, Model model) {
		String buscado = Busqueda.limpiar(q);
		List<Inscripcion> lista = inscripcionRepository.findAll().stream()
				.filter(i -> Sesion.puedeGestionar(i.getEvento()))
				.filter(i -> Busqueda.coincideTexto(buscado, i.getEvento().getTitulo(), i.getEstudiante().getNombre(),
						i.getEstudiante().getMatricula()))
				.sorted(Comparator.comparing(Inscripcion::getFechaInscripcion).reversed())
				.toList();
		model.addAttribute("listaInscripcion", lista);
		model.addAttribute("posiciones", inscripcionService.posiciones(lista));
		model.addAttribute("q", q);
		return "inscripcion/listaInscripcion";
	}

	// Resumen y cuatro tablas de un evento
	@GetMapping("/evento/{id}")
	public String deEvento(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Evento evento = eventoRepository.findById(id).orElse(null);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			attributes.addFlashAttribute("error", Sesion.MSG_EVENTO_AJENO);
			return "redirect:/inscripcion/listar";
		}
		List<Inscripcion> todas = inscripcionService.buscarPorEvento(id);
		model.addAttribute("evento", evento);
		model.addAttribute("solicitudes", deEstado(todas, EstadoInscripcion.SOLICITADA));
		model.addAttribute("inscritos", deEstado(todas, EstadoInscripcion.INSCRITO));
		model.addAttribute("espera", deEstado(todas, EstadoInscripcion.EN_LISTA_ESPERA));
		model.addAttribute("otros", todas.stream().filter(i -> !EstadoInscripcion.ACTIVAS.contains(i.getEstado())).toList());
		model.addAttribute("acepta", inscripcionService.aceptaInscripciones(evento));
		return "inscripcion/inscripcionesEvento";
	}

	// Estudiante: elige un evento. Personal: elige evento y busca al participante (o al reves).
	@GetMapping("/crear")
	public String crear(@RequestParam(required = false) Integer idEvento,
			@RequestParam(required = false) Integer idEstudiante, @RequestParam(required = false) String q, Model model) {
		List<Evento> eventos = eventoRepository.findAll().stream()
				.filter(inscripcionService::aceptaInscripciones)
				.filter(e -> !Sesion.esStaff() || Sesion.puedeGestionar(e))
				.sorted(Comparator.comparing(Evento::getFechaInicio))
				.toList();
		model.addAttribute("listaEvento", eventos);
		model.addAttribute("idEvento", idEvento);
		model.addAttribute("q", q);

		if (!Sesion.esStaff()) {
			Set<Integer> registrados = new HashSet<>();
			if (yo() != null) {
				inscripcionRepository.findByEstudianteIdAndEstadoIn(yo().getId(), EstadoInscripcion.ACTIVAS)
						.forEach(i -> registrados.add(i.getEvento().getId()));
			}
			model.addAttribute("registrados", registrados);
			return "inscripcion/formInscripcion";
		}

		Estudiante fijo = idEstudiante == null ? null : estudianteRepository.findById(idEstudiante).orElse(null);
		model.addAttribute("participante", fijo);
		model.addAttribute("evento", eventos.stream().filter(e -> e.getId().equals(idEvento)).findFirst().orElse(null));
		// No hay lista completa: se busca por nombre, apellido o numero de control
		String buscado = Busqueda.limpiar(q);
		if (fijo == null && buscado != null && idEvento != null) {
			model.addAttribute("resultados", estudianteRepository.findAll().stream()
					.filter(InscripcionWebController::inscribible)
					.filter(e -> Busqueda.coincideTexto(buscado, e.getNombre(), e.getMatricula()))
					.limit(30)
					.toList());
			Set<Integer> registrados = new HashSet<>();
			inscripcionService.buscarPorEvento(idEvento).stream()
					.filter(i -> EstadoInscripcion.ACTIVAS.contains(i.getEstado()))
					.forEach(i -> registrados.add(i.getEstudiante().getId()));
			model.addAttribute("registrados", registrados);
		}
		return "inscripcion/formInscripcion";
	}

	@PostMapping("/guardar")
	public String guardar(@RequestParam Integer idEvento, @RequestParam(required = false) Integer idEstudiante,
			@RequestParam(required = false) String volver, RedirectAttributes attributes) {
		String destino = Sesion.esStaff() ? destino(volver, idEvento, idEstudiante) : "redirect:/inscripcion/mias";
		try {
			if (Sesion.esStaff()) {
				Evento evento = eventoRepository.findById(idEvento).orElse(null);
				if (evento == null || !Sesion.puedeGestionar(evento)) {
					throw new IllegalStateException(Sesion.MSG_EVENTO_AJENO);
				}
			} else {
				// El estudiante solo se inscribe a si mismo, sin importar lo que llegue en el formulario
				if (yo() == null) {
					throw new IllegalStateException("Tu cuenta no tiene registro de participante");
				}
				idEstudiante = yo().getId();
			}
			Inscripcion ins = inscripcionService.inscribir(idEvento, idEstudiante);
			attributes.addFlashAttribute("msg", ins.getEstado() == EstadoInscripcion.INSCRITO ? "Inscripcion confirmada."
					: "No hay cupo: quedo en lista de espera.");
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return destino;
	}

	@PostMapping("/aceptar/{id}")
	public String aceptar(@PathVariable Integer id, @RequestParam(required = false) String volver,
			RedirectAttributes attributes) {
		return resolver(id, volver, attributes, () -> inscripcionService.aceptar(id).getEstado() == EstadoInscripcion.INSCRITO
				? "Solicitud aceptada: quedo inscrito." : "Solicitud aceptada: no hay cupo, quedo en lista de espera.");
	}

	@PostMapping("/rechazar/{id}")
	public String rechazar(@PathVariable Integer id, @RequestParam(required = false) String volver,
			RedirectAttributes attributes) {
		return resolver(id, volver, attributes, () -> {
			inscripcionService.rechazar(id);
			return "Solicitud rechazada.";
		});
	}

	@PostMapping("/cancelar/{id}")
	public String cancelar(@PathVariable Integer id, @RequestParam(required = false) String volver,
			RedirectAttributes attributes) {
		return resolver(id, volver, attributes, () -> {
			inscripcionService.cancelar(id);
			return "Se dio de baja el registro.";
		});
	}

	// Acciones sobre un registro: solo de eventos que administro
	private String resolver(Integer id, String volver, RedirectAttributes attributes,
			java.util.function.Supplier<String> accion) {
		Inscripcion ins = inscripcionRepository.findById(id).orElse(null);
		if (ins == null || !Sesion.puedeGestionar(ins.getEvento())) {
			attributes.addFlashAttribute("error", Sesion.MSG_EVENTO_AJENO);
			return "redirect:/inscripcion/listar";
		}
		String destino = destino(volver, ins.getEvento().getId(), ins.getEstudiante().getId());
		try {
			attributes.addFlashAttribute("msg", accion.get());
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return destino;
	}

	// Regresa a la pantalla desde la que se llego (solo destinos conocidos)
	private static String destino(String volver, Integer idEvento, Integer idEstudiante) {
		return switch (volver == null ? "" : volver) {
			case "evento" -> "redirect:/inscripcion/evento/" + idEvento;
			case "participante" -> "redirect:/participante/panel/" + idEstudiante;
			case "solicitudes" -> "redirect:/solicitud/listar";
			default -> "redirect:/inscripcion/listar";
		};
	}

	private Estudiante yo() {
		return estudianteRepository.findByUsuarioId(Sesion.idActual()).orElse(null);
	}

	private static boolean inscribible(Estudiante e) {
		return e.getUsuario() == null || (e.getUsuario().getRol() != RolUsuario.ADMINISTRADOR
				&& e.getUsuario().getEstatus() != null && e.getUsuario().getEstatus() == 1);
	}

	private static List<Inscripcion> deEstado(List<Inscripcion> lista, EstadoInscripcion estado) {
		return lista.stream().filter(i -> i.getEstado() == estado).toList();
	}
}
