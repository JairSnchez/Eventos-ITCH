package itch.tspw.config;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import itch.tspw.security.UsuarioPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Si la cuenta tiene una contrasena temporal (usuarios existentes o cuentas creadas por el administrador),
// solo puede entrar a la pantalla de cambio de contrasena hasta cambiarla.
@Component
public class CambioPasswordInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
			throws IOException {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal p && p.isDebeCambiarPassword()) {
			response.sendRedirect(request.getContextPath() + "/cambiar-password");
			return false;
		}
		return true;
	}
}
