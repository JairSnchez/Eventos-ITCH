package itch.tspw.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import itch.tspw.model.Evento;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.security.UsuarioPrincipal;

// Acceso al usuario conectado desde los controladores.
// Reglas: el ADMINISTRADOR puede todo; el ORGANIZADOR solo gestiona los eventos donde es el organizador.
public final class Sesion {

	private Sesion() {
	}

	public static UsuarioPrincipal actual() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		return auth != null && auth.getPrincipal() instanceof UsuarioPrincipal p ? p : null;
	}

	public static boolean esAdmin() {
		UsuarioPrincipal p = actual();
		return p != null && p.getRol() == RolUsuario.ADMINISTRADOR;
	}

	public static boolean esOrganizador() {
		UsuarioPrincipal p = actual();
		return p != null && p.getRol() == RolUsuario.ORGANIZADOR;
	}

	// Personal: administrador u organizador. Ven los QR, constancias y notificaciones de gestion
	public static boolean esStaff() {
		return esAdmin() || esOrganizador();
	}

	public static final String MSG_EVENTO_AJENO = "No puedes gestionar un evento que no es tuyo.";

	public static Integer idActual() {
		UsuarioPrincipal p = actual();
		return p != null ? p.getIdUsuario() : null;
	}

	// True si la cuenta conectada es la del usuario indicado (p. ej. dueno de un QR, constancia o notificacion)
	public static boolean esDe(Usuario usuario) {
		return usuario != null && usuario.getId() != null && usuario.getId().equals(idActual());
	}

	// True si el usuario conectado puede crear/editar/eliminar este evento
	public static boolean puedeGestionar(Evento evento) {
		if (esAdmin()) {
			return true;
		}
		UsuarioPrincipal p = actual();
		return esOrganizador() && evento != null && evento.getOrganizadorUsuario() != null
				&& evento.getOrganizadorUsuario().getId().equals(p.getIdUsuario());
	}
}
