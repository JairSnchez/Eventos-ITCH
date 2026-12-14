package itch.tspw.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Asistencia;
import itch.tspw.model.CodigoQR;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Estudiante;
import itch.tspw.model.Inscripcion;
import itch.tspw.repository.CodigoQRRepository;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.ICodigoQRService;
import itch.tspw.web.Sesion;
import itch.tspw.web.form.ValidarQRForm;
import jakarta.validation.Valid;

// QR personales: pantalla de cada participante, lista para el personal y registro tecleando el codigo
@Controller
@RequestMapping("/codigoqr")
public class CodigoQRWebController {

	// Tarjeta de un dia. estado: USADO, PENDIENTE o VENCIDO
	public record Tarjeta(int numero, CodigoQR qr, String imagen, String estado, boolean hoy) {
	}

	public record Grupo(Inscripcion inscripcion, List<Tarjeta> tarjetas) {
	}

	@Autowired
	private ICodigoQRService codigoQRService;

	@Autowired
	private CodigoQRRepository codigoQRRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@GetMapping("/listar")
	public String listar(Model model) {
		model.addAttribute("listaCodigoQR", codigoQRRepository.findAll().stream()
				.filter(qr -> Sesion.puedeGestionar(qr.getInscripcion().getEvento()))
				.toList());
		model.addAttribute("ahora", LocalDateTime.now());
		return "codigoqr/listaCodigoQR";
	}

	// Cada cuenta: los QR de sus inscripciones confirmadas
	@GetMapping("/mios")
	public String mios(Model model) {
		Estudiante yo = estudianteRepository.findByUsuarioId(Sesion.idActual()).orElse(null);
		List<Grupo> grupos = yo == null ? List.of()
				: inscripcionRepository.findByEstudianteIdOrderByFechaInscripcionDesc(yo.getId()).stream()
						.filter(i -> i.getEstado() == EstadoInscripcion.INSCRITO)
						.map(this::grupo)
						.toList();
		model.addAttribute("grupos", grupos);
		model.addAttribute("propios", true);
		return "codigoqr/tarjetas";
	}

	// El propio, o el de un evento que administro
	@GetMapping("/inscripcion/{id}")
	public String deInscripcion(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Inscripcion ins = inscripcionRepository.findById(id).orElse(null);
		if (ins == null || !(Sesion.esDe(ins.getEstudiante().getUsuario()) || Sesion.puedeGestionar(ins.getEvento()))) {
			attributes.addFlashAttribute("error", "No puedes ver un codigo QR que no es tuyo.");
			return "redirect:/codigoqr/mios";
		}
		if (ins.getEstado() != EstadoInscripcion.INSCRITO) {
			model.addAttribute("error", "Solo las inscripciones confirmadas (INSCRITO) tienen codigo QR.");
		}
		model.addAttribute("grupos", List.of(grupo(ins)));
		model.addAttribute("propios", Sesion.esDe(ins.getEstudiante().getUsuario()));
		return "codigoqr/tarjetas";
	}

	@GetMapping("/validar")
	public String validar(Model model) {
		if (!model.containsAttribute("validarQRForm")) {
			model.addAttribute("validarQRForm", new ValidarQRForm());
		}
		return "codigoqr/validarCodigoQR";
	}

	@PostMapping("/validar")
	public String procesarValidar(@Valid @ModelAttribute("validarQRForm") ValidarQRForm form,
								  BindingResult result, Model model) {
		if (result.hasErrors()) {
			return "codigoqr/validarCodigoQR";
		}
		try {
			// El codigo puede venir completo (la direccion del QR) o solo
			String codigo = form.getToken().trim();
			codigo = codigo.substring(codigo.lastIndexOf('/') + 1);
			if (!Sesion.puedeGestionar(codigoQRService.buscarPorCodigo(codigo).getInscripcion().getEvento())) {
				throw new IllegalStateException(Sesion.MSG_EVENTO_AJENO);
			}
			Asistencia asistencia = codigoQRService.validarYRegistrarAsistencia(codigo);
			model.addAttribute("asistencia", asistencia);
			return "codigoqr/resultadoValidacion";
		} catch (IllegalArgumentException | IllegalStateException e) {
			model.addAttribute("error", e.getMessage());
			return "codigoqr/validarCodigoQR";
		}
	}

	private Grupo grupo(Inscripcion ins) {
		List<CodigoQR> codigos = codigoQRService.deInscripcion(ins);
		LocalDateTime ahora = LocalDateTime.now();
		List<Tarjeta> tarjetas = new java.util.ArrayList<>();
		for (CodigoQR qr : codigos) {
			String estado = Boolean.TRUE.equals(qr.getFueUsado()) ? "USADO"
					: ahora.isAfter(qr.getFechaExpiracion()) ? "VENCIDO" : "PENDIENTE";
			tarjetas.add(new Tarjeta(tarjetas.size() + 1, qr, codigoQRService.imagen(qr), estado,
					qr.getFechaDia().equals(ahora.toLocalDate())));
		}
		return new Grupo(ins, tarjetas);
	}
}
