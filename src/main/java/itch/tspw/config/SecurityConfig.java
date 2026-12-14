package itch.tspw.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Seguridad del sistema: login con cuentas de la base de datos y permisos por rol.
// El orden importa: gana la primera regla que coincide, por eso lo especifico va antes que lo general.
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		String[] personal = { "ADMINISTRADOR", "ORGANIZADOR" };
		// Las vistas previas de PDF van en un marco de la misma aplicacion
		http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
		http.authorizeHttpRequests(auth -> auth
				// Publico: inicio, login, registro, eventos publicos y recursos estaticos
				.requestMatchers("/", "/login", "/registro", "/registro/**", "/publico/**",
						"/assets/**", "/imagenes/**", "/error", "/favicon.ico").permitAll()
				// Cualquier cuenta: lo propio (el controlador revisa de quien es cada dato)
				.requestMatchers("/cambiar-password", "/acceso-denegado", "/notificacion/listar",
						"/notificacion/leer/**", "/notificacion/marcartodas",
						"/codigoqr/inscripcion/**",
						"/constancia/vista/**", "/constancia/descargar/**", "/clima/eventos").authenticated()

				// Asistencia propia y QR del evento
				// Mis inscripciones, mis QR y mis constancias: el administrador no participa como asistente
					.requestMatchers("/inscripcion/mias", "/inscripcion/cancelarmia/**", "/codigoqr/mios", "/constancia/mias")
							.hasAnyRole("ESTUDIANTE", "DOCENTE", "INVITADO", "ORGANIZADOR")
					// Corregir o borrar asistencias: solo el administrador (el controlador tambien lo revisa)
					.requestMatchers("/asistencia/cambiar/**", "/asistencia/eliminar/**").hasRole("ADMINISTRADOR")
					.requestMatchers("/asistencia/mias").hasAnyRole("ESTUDIANTE", "DOCENTE", "ORGANIZADOR", "ADMINISTRADOR")
				.requestMatchers("/asistencia/registrarme/**").hasAnyRole("ESTUDIANTE", "DOCENTE", "INVITADO", "ORGANIZADOR")
				// Buscar alumnos y ver su historial
				.requestMatchers("/docente/**").hasAnyRole("DOCENTE", "ORGANIZADOR", "ADMINISTRADOR")
				// Ser organizador: estudiantes y docentes piden; solo el administrador responde
				.requestMatchers("/solicitudorganizador/nueva", "/solicitudorganizador/enviar")
						.hasAnyRole("ESTUDIANTE", "DOCENTE")
				// Inscripcion directa (estudiante y personal) y solicitudes (invitado y docente)
				.requestMatchers("/inscripcion/crear", "/inscripcion/guardar")
						.hasAnyRole("ADMINISTRADOR", "ORGANIZADOR", "ESTUDIANTE")
				.requestMatchers("/solicitud/nueva", "/solicitud/enviar").hasAnyRole("INVITADO", "DOCENTE", "ORGANIZADOR")

				// Organizacion: el organizador solo sobre sus eventos
				.requestMatchers("/evento/**", "/agenda/**", "/inscripcion/**", "/solicitud/**", "/asistencia/**",
						"/qr/evento/**", "/codigoqr/**", "/constancia/**", "/clima/**", "/reporte/**",
						"/notificacion/**", "/participante/**").hasAnyRole(personal)

				// Usuarios, solicitudes de organizador, categorias, espacios y cualquier ruta no declarada
				.anyRequest().hasRole("ADMINISTRADOR"))

				.formLogin(form -> form
						.loginPage("/login")
						.usernameParameter("username")
						.passwordParameter("password")
						// Si venia de una pagina protegida (p. ej. el QR del evento) regresa a ella
						.defaultSuccessUrl("/")
						.failureUrl("/login?error")
						.permitAll())

				.logout(logout -> logout
						.logoutSuccessUrl("/login?logout")
						.permitAll())

				// Sin privilegios: mensaje claro en lugar de la pagina de error generica
				.exceptionHandling(ex -> ex.accessDeniedHandler(accesoDenegado()));

		return http.build();
	}

	private AccessDeniedHandler accesoDenegado() {
		return new AccessDeniedHandler() {
			@Override
			public void handle(HttpServletRequest request, HttpServletResponse response,
							   org.springframework.security.access.AccessDeniedException ex)
					throws IOException, ServletException {
				response.sendRedirect(request.getContextPath() + "/acceso-denegado");
			}
		};
	}
}
