package itch.tspw.controller;

import java.util.List;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Constancia;
import itch.tspw.model.Evento;
import itch.tspw.repository.ConstanciaRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.service.IConstanciaService;
import itch.tspw.web.AccesoDocente;
import itch.tspw.web.Busqueda;
import itch.tspw.web.Sesion;

// Pantallas web de Constancias (tabla 10).
@Controller
@RequestMapping("/constancia")
public class ConstanciaWebController {

	@Autowired
	private IConstanciaService constanciaService;

	@Autowired
	private ConstanciaRepository constanciaRepository;

	@Autowired
	private EventoRepository eventoRepository;

	@PostMapping("/generar-evento")
	public String generarEvento(@RequestParam Integer idEvento, RedirectAttributes attributes) {
		Evento evento = eventoRepository.findById(idEvento).orElse(null);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			attributes.addFlashAttribute("error", Sesion.MSG_EVENTO_AJENO);
			return "redirect:/constancia/listar";
		}
		try {
			var r = constanciaService.generarDeEvento(idEvento);
			attributes.addFlashAttribute("msg", "Constancias nuevas: " + r.nuevas() + ". Ya tenian constancia: "
					+ r.existentes() + ". No llegaron al minimo de asistencia: " + r.noCumplen() + ".");
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/evento/detalle/" + idEvento;
	}

	@Autowired
	private AccesoDocente accesoDocente;

	// Administrador: cualquiera; organizador: las de sus eventos; los demas: solo las suyas.
	// Sin "descargar" se muestra en el navegador (vista previa).
	@GetMapping("/descargar/{id}")
	@ResponseBody
	public ResponseEntity<Resource> descargar(@PathVariable Integer id,
											  @RequestParam(value = "adjunto", defaultValue = "false") boolean adjunto) {
		Constancia c = constanciaRepository.findById(id).orElse(null);
		if (c == null) {
			return ResponseEntity.notFound().build();
		}
		if (!puedeDescargar(c)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
		}
		Path archivo = constanciaService.pdf(c);
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						(adjunto ? "attachment" : "inline") + "; filename=\"" + archivo.getFileName() + "\"")
				.body(new FileSystemResource(archivo));
	}

	// Vista previa antes de descargar: datos de la constancia y el PDF incrustado
	@GetMapping("/vista/{id}")
	public String vista(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Constancia c = constanciaRepository.findById(id).orElse(null);
		String inicio = Sesion.esStaff() ? "redirect:/constancia/listar" : "redirect:/constancia/mias";
		if (c == null || !puedeDescargar(c)) {
			attributes.addFlashAttribute("error", "No puedes ver esta constancia");
			return inicio;
		}
		model.addAttribute("c", c);
		return "constancia/vistaConstancia";
	}

	private boolean puedeDescargar(Constancia c) {
		// La propia, o la de un evento que administro
		return Sesion.esDe(c.getEstudiante().getUsuario()) || Sesion.puedeGestionar(c.getEvento());
	}

	// Estudiante, docente o invitado: solo sus propias constancias
	@GetMapping("/mias")
	public String mias(Model model, RedirectAttributes attributes) {
		if (!accesoDocente.puedeVerMisRegistros()) {
			attributes.addFlashAttribute("error", AccesoDocente.MENSAJE_NO_PARTICIPA);
			return "redirect:/";
		}
		model.addAttribute("listaConstancia",
				constanciaRepository.findByEstudianteUsuarioIdOrderByFechaEmisionDesc(Sesion.idActual()));
		model.addAttribute("misConstancias", true);
		return "constancia/listaConstancia";
	}

	// Busqueda por folio, participante o evento
	@GetMapping("/listar")
	public String listar(@RequestParam(value = "q", required = false) String q, Model model) {
		String buscado = Busqueda.limpiar(q);
		List<Constancia> lista = constanciaRepository.findAll().stream()
				.filter(c -> Sesion.puedeGestionar(c.getEvento()))
				.filter(c -> Busqueda.coincideTexto(buscado, c.getFolioUnico(), c.getEstudiante().getNombre(),
						c.getEvento().getTitulo()))
				.sorted((a, b) -> b.getFechaEmision().compareTo(a.getFechaEmision()))
				.toList();
		model.addAttribute("listaConstancia", lista);
		model.addAttribute("q", q);
		return "constancia/listaConstancia";
	}
}
