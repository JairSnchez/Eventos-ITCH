package itch.tspw.config;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import itch.tspw.model.Estudiante;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.UsuarioRepository;

// Al arrancar: asigna rol y contrasena temporal a las cuentas que existian antes del login,
// y crea las cuentas de prueba (solo si no existen). Es seguro ejecutarlo varias veces.
// Las contrasenas vienen de la configuracion: ninguna se escribe en el codigo.
@Component
@org.springframework.core.annotation.Order(2)
public class DataInitializer implements ApplicationRunner {

	@Autowired
	private itch.tspw.service.ICuentaService cuentaService;

	// Si no se configura, se usa una al azar que nadie conoce
	@Value("${app.cuentas.password-temporal:}")
	private String passwordTemporal;

	// Sin valor, la cuenta correspondiente no se crea
	@Value("${app.cuentas.password-admin:}")
	private String passwordAdmin;

	@Value("${app.cuentas.password-prueba:}")
	private String passwordPrueba;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Override
	public void run(ApplicationArguments args) {
		// 1. Cuentas existentes: sin username o sin contrasena -> estudiante con contrasena temporal
		for (Usuario u : usuarioRepository.findAll()) {
			if (u.getUsername() == null || u.getPassword() == null) {
				u.setUsername("usuario" + u.getId());
				u.setPassword(passwordEncoder.encode(
						passwordTemporal.isBlank() ? UUID.randomUUID().toString() : passwordTemporal));
				u.setRol(RolUsuario.ESTUDIANTE);
				u.setEstatus(1);
				if (u.getFechaRegistro() == null) {
					u.setFechaRegistro(LocalDateTime.now());
				}
				u.setDebeCambiarPassword(true);
				usuarioRepository.save(u);
			}
		}

		// 2. Cuentas de prueba (solo las que tengan contrasena configurada)
		crearSiNoExiste("admin", "Administrador", "Sistema", "admin@itch.local", passwordAdmin,
				RolUsuario.ADMINISTRADOR, null);
		crearSiNoExiste("organizador", "Organizador", "Prueba", "organizador@itch.local", passwordPrueba,
				RolUsuario.ORGANIZADOR, null);
		crearSiNoExiste("docente", "Docente", "Prueba", "docente@itch.local", passwordPrueba,
				RolUsuario.DOCENTE, "DOC-PRUEBA-001");
		crearSiNoExiste("estudiante", "Estudiante", "Prueba", "estudiante@itch.local", passwordPrueba,
				RolUsuario.ESTUDIANTE, "EST-PRUEBA-001");

		// 3. Toda cuenta participante necesita su registro de estudiante (invitados y organizadores incluidos)
		usuarioRepository.findAll().forEach(cuentaService::asegurarParticipante);
	}

	private void crearSiNoExiste(String username, String nombre, String apellidos, String correo, String password,
								 RolUsuario rol, String matricula) {
		if (password.isBlank() || usuarioRepository.existsByUsername(username)) {
			return;
		}
		Usuario u = new Usuario();
		u.setNombre(nombre);
		u.setApellidos(apellidos);
		u.setUsername(username);
		u.setCorreo(correo);
		u.setPassword(passwordEncoder.encode(password));
		u.setRol(rol);
		u.setEstatus(1);
		u.setFechaRegistro(LocalDateTime.now());
		u.setDebeCambiarPassword(false);
		usuarioRepository.save(u);

		if (matricula != null && !estudianteRepository.existsByMatricula(matricula)) {
			Estudiante e = new Estudiante();
			e.setNombre(nombre + " " + apellidos);
			e.setMatricula(matricula);
			e.setCorreo(correo);
			e.setUsuario(u);
			estudianteRepository.save(e);
		}
	}
}
