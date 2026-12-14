package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.service.ISolicitudOrganizadorService;
import itch.tspw.web.Sesion;

// Estudiantes y docentes piden ser ORGANIZADOR; el administrador acepta o rechaza la solicitud.
@Controller
@RequestMapping("/solicitudorganizador")
public class SolicitudOrganizadorWebController {

	@Autowired
	private ISolicitudOrganizadorService solicitudService;

	@GetMapping("/nueva")
	public String nueva(Model model) {
		model.addAttribute("misSolicitudes", solicitudService.buscarDeUsuario(Sesion.idActual()));
		return "solicitudorganizador/formSolicitud";
	}

	@PostMapping("/enviar")
	public String enviar(@RequestParam(value = "motivo", required = false) String motivo, RedirectAttributes attributes) {
		try {
			solicitudService.solicitar(Sesion.idActual(), motivo);
			attributes.addFlashAttribute("msg", "Tu solicitud se envio al administrador. Te llegara una notificacion con su respuesta.");
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/solicitudorganizador/nueva";
	}

	@GetMapping("/listar")
	public String listar(Model model) {
		model.addAttribute("listaSolicitud", solicitudService.buscarTodas());
		return "solicitudorganizador/listaSolicitud";
	}

	@PostMapping("/aceptar/{id}")
	public String aceptar(@PathVariable Integer id, RedirectAttributes attributes) {
		try {
			solicitudService.aceptar(id);
			attributes.addFlashAttribute("msg", "Solicitud aceptada: la cuenta ahora es ORGANIZADOR.");
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/solicitudorganizador/listar";
	}

	@PostMapping("/rechazar/{id}")
	public String rechazar(@PathVariable Integer id, RedirectAttributes attributes) {
		try {
			solicitudService.rechazar(id);
			attributes.addFlashAttribute("msg", "Solicitud rechazada.");
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/solicitudorganizador/listar";
	}
}
