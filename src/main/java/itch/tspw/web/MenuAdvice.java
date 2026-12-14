package itch.tspw.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import itch.tspw.model.Usuario;
import itch.tspw.repository.NotificacionRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.security.UsuarioPrincipal;

// Datos del usuario conectado para el encabezado: nombre, rol, foto y que opciones del menu le tocan.
@ControllerAdvice
public class MenuAdvice {

	@Autowired
	private AccesoDocente accesoDocente;

	@Autowired
	private NotificacionRepository notificacionRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@ModelAttribute
	public void cargarUsuarioActual(Model model) {
		UsuarioPrincipal p = Sesion.actual();
		if (p == null) {
			model.addAttribute("sesionIniciada", false);
			return;
		}
		model.addAttribute("sesionIniciada", true);
		model.addAttribute("nombreUsuario", p.getNombreCompleto());
		model.addAttribute("rolActual", p.getRol().name());
		model.addAttribute("fotoUsuario",
				usuarioRepository.findById(p.getIdUsuario()).map(Usuario::getFotografia).orElse(Archivos.SIN_IMAGEN));
		model.addAttribute("puedeVerConstancias", accesoDocente.puedeVerMisRegistros());
		model.addAttribute("notificacionesPendientes",
				notificacionRepository.countByUsuarioIdAndLeidoFalse(p.getIdUsuario()));
	}
}
