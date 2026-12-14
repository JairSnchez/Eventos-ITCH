package itch.tspw.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Notificacion;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.model.Usuario;
import itch.tspw.repository.NotificacionRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.INotificacionService;
import itch.tspw.web.Sesion;
import itch.tspw.web.form.NotificacionForm;
import jakarta.validation.Valid;

// Pantallas web de Notificaciones (tabla 11).
@Controller
@RequestMapping("/notificacion")
public class NotificacionWebController {

	@Autowired
	private INotificacionService notificacionService;

	@Autowired
	private NotificacionRepository notificacionRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	// Cada usuario ve solo sus notificaciones; el administrador ve todas (y busca tambien por persona)
	@GetMapping("/listar")
	public String listar(@RequestParam(value = "q", required = false) String q, Model model) {
		String buscado = itch.tspw.web.Busqueda.limpiar(q);
		boolean admin = Sesion.esAdmin();
		List<Notificacion> lista = (admin
				? notificacionRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaEnvio"))
				: notificacionRepository.findByUsuarioIdOrderByFechaEnvioDesc(Sesion.idActual())).stream()
				.filter(n -> itch.tspw.web.Busqueda.coincideTexto(buscado, n.getTitulo(),
						admin ? n.getUsuario().getNombreCompleto() : null, admin ? n.getUsuario().getUsername() : null))
				.toList();
		model.addAttribute("listaNotificacion", lista);
		model.addAttribute("miId", Sesion.idActual());
		model.addAttribute("q", q);
		model.addAttribute("puedeEnviar", Sesion.esStaff());
		return "notificacion/listaNotificacion";
	}

	@GetMapping("/enviar")
	public String enviar(Model model) {
		if (!model.containsAttribute("notificacionForm")) {
			model.addAttribute("notificacionForm", new NotificacionForm());
		}
		cargarCatalogos(model);
		return "notificacion/formNotificacion";
	}

	@PostMapping("/guardar")
	public String guardar(@Valid @ModelAttribute("notificacionForm") NotificacionForm form,
						  BindingResult result, Model model, RedirectAttributes attributes) {
		if (result.hasErrors()) {
			cargarCatalogos(model);
			return "notificacion/formNotificacion";
		}
		try {
			notificacionService.enviar(form.getIdUsuario(), form.getTitulo().trim(),
					form.getMensaje().trim(), form.getTipo());
			attributes.addFlashAttribute("msg", "Notificacion enviada.");
			return "redirect:/notificacion/listar";
		} catch (IllegalArgumentException | IllegalStateException e) {
			model.addAttribute("error", e.getMessage());
			cargarCatalogos(model);
			return "notificacion/formNotificacion";
		}
	}

	// Marca como leidas solo las notificaciones del usuario conectado
	@PostMapping("/marcartodas")
	public String marcarTodas(RedirectAttributes attributes) {
		int marcadas = 0;
		for (Notificacion n : notificacionRepository.findByUsuarioIdOrderByFechaEnvioDesc(Sesion.idActual())) {
			if (!Boolean.TRUE.equals(n.getLeido())) {
				notificacionService.marcarLeida(n.getId());
				marcadas++;
			}
		}
		attributes.addFlashAttribute("msg", marcadas + " notificaciones marcadas como leidas.");
		return "redirect:/notificacion/listar";
	}

	@PostMapping("/leer/{id}")
	public String marcarLeida(@PathVariable Integer id, RedirectAttributes attributes) {
		Notificacion n = notificacionRepository.findById(id).orElse(null);
		if (n == null || !Sesion.esDe(n.getUsuario())) {
			attributes.addFlashAttribute("error", "No puedes marcar como leida una notificacion que no es tuya");
			return "redirect:/notificacion/listar";
		}
		try {
			notificacionService.marcarLeida(id);
			attributes.addFlashAttribute("msg", "Notificacion marcada como leida.");
		} catch (IllegalArgumentException | IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/notificacion/listar";
	}

	private void cargarCatalogos(Model model) {
		List<Usuario> usuarios = usuarioRepository.findAll();
		model.addAttribute("listaUsuario", usuarios);
		model.addAttribute("listaTipos", TipoNotificacion.values());
	}
}
