package itch.tspw.controller;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Estudiante;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.RolUsuario;
import itch.tspw.repository.ConstanciaRepository;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.NotificacionRepository;
import itch.tspw.service.IInscripcionService;
import itch.tspw.web.Busqueda;
import itch.tspw.web.Sesion;

// Participantes (estudiantes, docentes e invitados activos) y el panel de cada uno.
@Controller
@RequestMapping("/participante")
public class ParticipanteWebController {

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private NotificacionRepository notificacionRepository;

	@Autowired
	private ConstanciaRepository constanciaRepository;

	@Autowired
	private IInscripcionService inscripcionService;

	@GetMapping("/listar")
	public String listar(@RequestParam(required = false) String q, Model model) {
		String buscado = Busqueda.limpiar(q);
		List<Estudiante> lista = estudianteRepository.findAll().stream()
				.filter(ParticipanteWebController::esParticipante)
				.filter(e -> Busqueda.coincideTexto(buscado, e.getNombre(), e.getMatricula(), e.getCorreo()))
				.sorted(Comparator.comparing(Estudiante::getNombre, String.CASE_INSENSITIVE_ORDER))
				.toList();
		Map<Integer, Long> sinLeer = new HashMap<>();
		lista.forEach(e -> sinLeer.put(e.getId(),
				notificacionRepository.countByUsuarioIdAndLeidoFalse(e.getUsuario().getId())));
		model.addAttribute("lista", lista);
		model.addAttribute("sinLeer", sinLeer);
		model.addAttribute("q", q);
		return "participante/listaParticipante";
	}

	@GetMapping("/panel/{id}")
	public String panel(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Estudiante e = estudianteRepository.findById(id).orElse(null);
		if (e == null || e.getUsuario() == null) {
			attributes.addFlashAttribute("error", "El participante no existe");
			return "redirect:/participante/listar";
		}
		List<Inscripcion> inscripciones = inscripcionService.buscarPorEstudiante(id);
		model.addAttribute("participante", e);
		model.addAttribute("inscripciones", inscripciones);
		model.addAttribute("posiciones", inscripcionService.posiciones(inscripciones));
		// El organizador solo ve las constancias de sus eventos
		model.addAttribute("constancias", constanciaRepository
				.findByEstudianteUsuarioIdOrderByFechaEmisionDesc(e.getUsuario().getId()).stream()
				.filter(c -> Sesion.puedeGestionar(c.getEvento())).toList());
		model.addAttribute("gestionables", inscripciones.stream()
				.filter(i -> Sesion.puedeGestionar(i.getEvento())).map(Inscripcion::getId).toList());
		if (Sesion.esAdmin()) {
			model.addAttribute("notificaciones",
					notificacionRepository.findByUsuarioIdOrderByFechaEnvioDesc(e.getUsuario().getId()));
		}
		return "participante/panelParticipante";
	}

	private static boolean esParticipante(Estudiante e) {
		return e.getUsuario() != null && Objects.equals(e.getUsuario().getEstatus(), 1)
				&& (e.getUsuario().getRol() == RolUsuario.ESTUDIANTE || e.getUsuario().getRol() == RolUsuario.DOCENTE
						|| e.getUsuario().getRol() == RolUsuario.INVITADO);
	}
}
