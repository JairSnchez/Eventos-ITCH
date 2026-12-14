package itch.tspw.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Estudiante;
import itch.tspw.model.RolUsuario;
import itch.tspw.security.UsuarioPrincipal;
import itch.tspw.web.Sesion;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.web.Busqueda;

// Docente: busca estudiantes y consulta su historial de asistencia (dia por dia).
// La regla de acceso por rol esta en SecurityConfig (DOCENTE y ADMINISTRADOR).
@Controller
@RequestMapping("/docente")
public class DocenteWebController {

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private IAsistenciaService asistenciaService;

	// El docente solo consulta estudiantes; organizador y administrador, a cualquier participante
	private static boolean puedeConsultar(Estudiante e) {
		UsuarioPrincipal yo = Sesion.actual();
		return yo.getRol() != RolUsuario.DOCENTE || e.getUsuario() == null
				|| e.getUsuario().getRol() == RolUsuario.ESTUDIANTE;
	}

	@GetMapping("/estudiantes")
	public String estudiantes(@RequestParam(value = "q", required = false) String q, Model model) {
		String buscado = Busqueda.limpiar(q);
		List<Estudiante> lista = estudianteRepository.findAll().stream()
				.filter(DocenteWebController::puedeConsultar)
				.filter(e -> Busqueda.coincideTexto(buscado, e.getNombre(), e.getMatricula()))
				.toList();
		model.addAttribute("listaEstudiante", lista);
		model.addAttribute("q", q);
		return "docente/buscarEstudiantes";
	}

	@GetMapping("/historial/{id}")
	public String historial(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Estudiante est = estudianteRepository.findById(id).orElse(null);
		if (est == null || !puedeConsultar(est)) {
			attributes.addFlashAttribute("error", "El estudiante no existe");
			return "redirect:/docente/estudiantes";
		}
		model.addAttribute("estudiante", est);
		model.addAttribute("filas", asistenciaService.historial(est.getId()));
		return "docente/historialEstudiante";
	}
}
