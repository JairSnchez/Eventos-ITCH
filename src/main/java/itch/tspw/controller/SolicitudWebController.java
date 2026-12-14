package itch.tspw.controller;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Estudiante;
import itch.tspw.model.Evento;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.IInscripcionService;
import itch.tspw.web.Sesion;

// Solicitudes de inscripcion: docente, invitado y organizador las envian;
// el organizador del evento o el administrador las resuelven (en /inscripcion/aceptar y /rechazar).
@Controller
@RequestMapping("/solicitud")
public class SolicitudWebController {

	@Autowired
	private IInscripcionService inscripcionService;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@GetMapping("/nueva")
	public String nueva(Model model) {
		Integer yo = Sesion.idActual();
		// El organizador no se inscribe a sus propios eventos
		model.addAttribute("listaEvento", eventoRepository.findAll().stream()
				.filter(inscripcionService::aceptaInscripciones)
				.filter(e -> e.getOrganizadorUsuario() == null || !e.getOrganizadorUsuario().getId().equals(yo))
				.sorted(Comparator.comparing(Evento::getFechaInicio))
				.toList());
		Map<Integer, EstadoInscripcion> misEstados = new HashMap<>();
		estudianteRepository.findByUsuarioId(yo).ifPresent(e -> inscripcionRepository
				.findByEstudianteIdAndEstadoIn(e.getId(), EstadoInscripcion.ACTIVAS)
				.forEach(i -> misEstados.put(i.getEvento().getId(), i.getEstado())));
		model.addAttribute("misEstados", misEstados);
		return "solicitud/formSolicitud";
	}

	@PostMapping("/enviar")
	public String enviar(@RequestParam Integer idEvento, RedirectAttributes attributes) {
		try {
			Estudiante yo = estudianteRepository.findByUsuarioId(Sesion.idActual())
					.orElseThrow(() -> new IllegalStateException("Tu cuenta no tiene registro de participante"));
			inscripcionService.solicitar(idEvento, yo.getId());
			attributes.addFlashAttribute("msg", "Solicitud enviada. El organizador o el administrador la revisaran.");
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/solicitud/nueva";
	}

	// Pendientes: el administrador ve todas; el organizador solo las de sus eventos
	@GetMapping("/listar")
	public String listar(Model model) {
		model.addAttribute("listaSolicitud", inscripcionRepository.findByEstadoIn(List.of(EstadoInscripcion.SOLICITADA))
				.stream()
				.filter(i -> Sesion.puedeGestionar(i.getEvento()))
				.sorted(Comparator.comparing(i -> i.getFechaInscripcion()))
				.toList());
		return "solicitud/listaSolicitud";
	}
}
