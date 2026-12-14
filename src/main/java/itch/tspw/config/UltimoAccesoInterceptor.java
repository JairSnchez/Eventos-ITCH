package itch.tspw.config;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import itch.tspw.repository.UsuarioRepository;
import itch.tspw.web.Sesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Guarda la ultima vez que el usuario uso el sistema.
@Component
public class UltimoAccesoInterceptor implements HandlerInterceptor {

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		Integer id = Sesion.idActual();
		if (id != null) {
			LocalDateTime ahora = LocalDateTime.now();
			usuarioRepository.registrarAcceso(id, ahora, ahora.minusMinutes(1));
		}
		return true;
	}
}
