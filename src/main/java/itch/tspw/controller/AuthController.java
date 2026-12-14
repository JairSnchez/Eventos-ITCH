package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.security.UsuarioPrincipal;
import itch.tspw.service.ICuentaService;
import itch.tspw.service.ICuentaService.DatosCuenta;
import itch.tspw.service.DatosInvalidos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Inicio de sesion, registro publico, cambio de contrasena obligatorio y aviso de privilegios insuficientes.
@Controller
public class AuthController {

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ICuentaService cuentaService;

	@GetMapping("/login")
	public String login() {
		return "login";
	}

	@GetMapping("/acceso-denegado")
	public String accesoDenegado() {
		return "accesoDenegado";
	}

	@GetMapping("/registro")
	public String registro() {
		return "registro";
	}

	// Registro publico: estudiantes del Tecnologico e invitados de otra institucion
	@PostMapping("/registro/guardar")
	public String guardarRegistro(@RequestParam(required = false) RolUsuario tipo,
			@RequestParam String identificador, @RequestParam String nombre, @RequestParam String apellidos,
			@RequestParam String correo, @RequestParam(required = false) String telefono,
			@RequestParam String password, @RequestParam(required = false) MultipartFile foto,
			Model model, RedirectAttributes attributes) {
		DatosCuenta datos = new DatosCuenta(identificador, nombre, apellidos, correo, telefono, password, tipo);
		try {
			Usuario u = cuentaService.registrar(datos, foto);
			attributes.addFlashAttribute("msg",
					"Cuenta creada. Ya puedes iniciar sesion con tu numero de control / RFC (" + u.getUsername() + ").");
			return "redirect:/login";
		} catch (DatosInvalidos e) {
			model.addAttribute("errores", e.getErrores());
			model.addAttribute("datos", datos);
			return "registro";
		}
	}

	@GetMapping("/cambiar-password")
	public String cambiarPassword(Model model) {
		model.addAttribute("obligatorio", usuarioActual() != null && usuarioActual().isDebeCambiarPassword());
		return "cambiarPassword";
	}

	// Cambia la contrasena y cierra la sesion: el usuario vuelve a entrar con la nueva
	@PostMapping("/cambiar-password")
	public String guardarCambioPassword(@RequestParam String nueva, @RequestParam String confirmar,
										HttpServletRequest request, HttpServletResponse response, Model model) {
		UsuarioPrincipal principal = usuarioActual();
		if (principal == null) {
			return "redirect:/login";
		}
		String error = null;
		if (nueva.length() < 8) {
			error = "La nueva contrasena debe tener al menos 8 caracteres";
		} else if (!nueva.equals(confirmar)) {
			error = "La confirmacion no coincide con la nueva contrasena";
		} else if (passwordEncoder.matches(nueva, principal.getPassword())) {
			error = "Elige una contrasena distinta a la actual";
		}
		if (error != null) {
			model.addAttribute("error", error);
			model.addAttribute("obligatorio", principal.isDebeCambiarPassword());
			return "cambiarPassword";
		}

		Usuario u = usuarioRepository.findByUsername(principal.getUsername()).orElseThrow();
		u.setPassword(passwordEncoder.encode(nueva));
		u.setDebeCambiarPassword(false);
		usuarioRepository.save(u);

		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		new SecurityContextLogoutHandler().logout(request, response, auth);
		return "redirect:/login?cambiada";
	}

	private UsuarioPrincipal usuarioActual() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		return auth != null && auth.getPrincipal() instanceof UsuarioPrincipal p ? p : null;
	}
}
