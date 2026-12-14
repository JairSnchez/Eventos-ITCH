package itch.tspw.service.jpa;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import itch.tspw.model.Estudiante;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.DatosInvalidos;
import itch.tspw.service.ICuentaService;
import itch.tspw.web.Archivos;

@Service
public class CuentaServiceJPA implements ICuentaService {

	static final int MINIMO_PASSWORD = 8;
	private static final Pattern NUMERO_CONTROL = Pattern.compile("[A-Z0-9]{8}");
	private static final Pattern RFC = Pattern.compile("[A-ZÑ&]{4}[0-9]{6}[A-Z0-9]{3}");
	private static final Pattern CORREO = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private Archivos archivos;

	// Sin espacios y en mayusculas
	static String normalizar(String identificador) {
		return identificador == null ? "" : identificador.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
	}

	// null si el formato es correcto para el rol
	static String errorDeFormato(String id, RolUsuario rol) {
		boolean control = NUMERO_CONTROL.matcher(id).matches();
		boolean rfc = RFC.matcher(id).matches();
		return switch (rol) {
			case ESTUDIANTE, DOCENTE -> control ? null : "El numero de control debe tener 8 letras o numeros";
			case INVITADO -> rfc ? null : "El RFC debe tener 13 caracteres: 4 letras, 6 numeros (AAMMDD) y 3 de homoclave";
			case ORGANIZADOR, ADMINISTRADOR -> control || rfc ? null
					: "Escribe un numero de control (8) o un RFC (13)";
		};
	}

	@Override
	@Transactional
	public Usuario registrar(DatosCuenta datos, MultipartFile foto) {
		// Cualquier otro tipo se trata como estudiante
		RolUsuario rol = datos.rol() == RolUsuario.INVITADO ? RolUsuario.INVITADO : RolUsuario.ESTUDIANTE;
		DatosCuenta d = new DatosCuenta(datos.identificador(), datos.nombre(), datos.apellidos(), datos.correo(),
				datos.telefono(), datos.password(), rol);
		return alta(d, foto, false);
	}

	@Override
	@Transactional
	public Usuario crear(DatosCuenta datos, MultipartFile foto) {
		return alta(datos, foto, true);
	}

	private Usuario alta(DatosCuenta d, MultipartFile foto, boolean porAdministrador) {
		String id = normalizar(d.identificador());
		List<String> errores = validarComunes(d, foto);
		if (d.password() == null || d.password().isEmpty()) {
			errores.add("La contrasena es obligatoria");
		}
		if (d.rol() != null) {
			String formato = errorDeFormato(id, d.rol());
			if (formato != null) {
				errores.add(formato);
			}
		}

		// Solo el administrador puede reactivar una cuenta dada de baja
		Usuario existente = buscarPorIdentificador(id);
		boolean reactivar = porAdministrador && existente != null && !activa(existente);
		if (existente != null && !reactivar) {
			errores.add(porAdministrador || activa(existente) ? "Ese numero de control o RFC ya esta registrado"
					: "Esa cuenta esta dada de baja: pide al administrador que la reactive");
		}
		Estudiante participante = estudianteRepository.findByMatricula(id).orElse(null);
		if (existente == null && participante != null && (participante.getUsuario() != null || !porAdministrador)) {
			errores.add("Ese numero de control o RFC ya esta registrado: acude con el administrador");
		}
		validarCorreo(d.correo(), reactivar ? existente : null, errores);
		lanzarSiHay(errores);

		Usuario u = reactivar ? existente : new Usuario();
		u.setUsername(id);
		u.setRol(d.rol());
		u.setEstatus(1);
		u.setPassword(passwordEncoder.encode(d.password()));
		u.setDebeCambiarPassword(porAdministrador);
		if (!reactivar) {
			u.setFechaRegistro(LocalDateTime.now());
		}
		copiarDatos(u, d, id);
		cambiarFoto(u, foto);
		usuarioRepository.save(u);
		asegurarParticipante(u);
		sincronizarParticipante(u, null);
		return u;
	}

	@Override
	@Transactional
	public Usuario actualizar(Integer idUsuario, DatosCuenta d, MultipartFile foto, boolean esPropia) {
		Usuario u = usuarioRepository.findById(idUsuario)
				.orElseThrow(() -> new DatosInvalidos(List.of("La cuenta no existe")));
		String id = normalizar(d.identificador());
		// Las cuentas anteriores conservan su usuario: el formato solo se exige si se cambia
		boolean cambiaId = !id.equals(normalizar(u.getUsername()));

		List<String> errores = validarComunes(d, foto);
		if (esPropia && d.rol() != u.getRol()) {
			errores.add("No puedes cambiar tu propio rol");
		}
		if (cambiaId && d.rol() != null) {
			String formato = errorDeFormato(id, d.rol());
			if (formato != null) {
				errores.add(formato);
			}
			Usuario otro = buscarPorIdentificador(id);
			boolean ocupado = otro != null && !otro.getId().equals(idUsuario);
			Estudiante participante = estudianteRepository.findByMatricula(id).orElse(null);
			if (ocupado || (participante != null && (participante.getUsuario() == null
					|| !participante.getUsuario().getId().equals(idUsuario)))) {
				errores.add("Ese numero de control o RFC ya esta registrado");
			}
		}
		validarCorreo(d.correo(), u, errores);
		lanzarSiHay(errores);

		String idAnterior = u.getUsername();
		if (cambiaId) {
			u.setUsername(id);
		}
		u.setRol(d.rol());
		copiarDatos(u, d, cambiaId ? id : null);
		if (d.password() != null && !d.password().isEmpty()) {
			u.setPassword(passwordEncoder.encode(d.password()));
			u.setDebeCambiarPassword(!esPropia);
		}
		cambiarFoto(u, foto);
		usuarioRepository.save(u);
		asegurarParticipante(u);
		sincronizarParticipante(u, cambiaId ? idAnterior : null);
		return u;
	}

	@Override
	@Transactional
	public void asegurarParticipante(Usuario u) {
		if (u.getRol() == null || u.getRol() == RolUsuario.ADMINISTRADOR
				|| estudianteRepository.findByUsuarioId(u.getId()).isPresent()) {
			return;
		}
		String matricula = u.getRfc() != null && !u.getRfc().isBlank() ? u.getRfc() : u.getUsername();
		Estudiante e = estudianteRepository.findByMatricula(matricula).orElse(null);
		if (e == null || e.getUsuario() != null) {
			if (e != null) {
				matricula = "U" + u.getId();
			}
			e = new Estudiante();
			e.setMatricula(matricula);
		}
		e.setNombre(u.getNombreCompleto());
		e.setCorreo(u.getCorreo());
		e.setUsuario(u);
		estudianteRepository.save(e);
	}

	// El registro de participante copia el nombre, el correo y (si cambio) el identificador de la cuenta
	private void sincronizarParticipante(Usuario u, String idAnterior) {
		estudianteRepository.findByUsuarioId(u.getId()).ifPresent(e -> {
			e.setNombre(u.getNombreCompleto());
			e.setCorreo(u.getCorreo());
			if (idAnterior != null) {
				e.setMatricula(u.getUsername());
			}
			estudianteRepository.save(e);
		});
	}

	private List<String> validarComunes(DatosCuenta d, MultipartFile foto) {
		List<String> errores = new ArrayList<>();
		if (vacio(d.nombre())) {
			errores.add("El nombre es obligatorio");
		}
		if (vacio(d.apellidos())) {
			errores.add("Los apellidos son obligatorios");
		}
		if (d.rol() == null) {
			errores.add("El rol es obligatorio");
		}
		if (vacio(d.identificador())) {
			errores.add("El numero de control o RFC es obligatorio");
		}
		if (d.password() != null && !d.password().isEmpty() && d.password().length() < MINIMO_PASSWORD) {
			errores.add("La contrasena debe tener al menos " + MINIMO_PASSWORD + " caracteres");
		}
		if (d.telefono() != null && d.telefono().trim().length() > 20) {
			errores.add("El telefono no puede pasar de 20 caracteres");
		}
		// El telefono es solo numero: no se acepta un nombre de usuario ni letras
		if (!vacio(d.telefono()) && !d.telefono().trim().matches("[0-9+()\\- ]{7,20}")) {
			errores.add("El telefono solo puede tener numeros, espacios y los signos + ( ) -");
		}
		if (Archivos.hayArchivo(foto) && !Archivos.esImagen(foto)) {
			errores.add("La fotografia debe ser una imagen (jpg, png, gif o webp)");
		}
		return errores;
	}

	private void validarCorreo(String correo, Usuario actual, List<String> errores) {
		String c = correo == null ? "" : correo.trim();
		if (!CORREO.matcher(c).matches()) {
			errores.add("El correo electronico no es valido");
		} else if ((actual == null || !c.equalsIgnoreCase(actual.getCorreo())) && usuarioRepository.existsByCorreo(c)) {
			errores.add("Ese correo ya esta registrado");
		}
	}

	private Usuario buscarPorIdentificador(String id) {
		return usuarioRepository.findByUsername(id).or(() -> usuarioRepository.findByRfc(id)).orElse(null);
	}

	private void copiarDatos(Usuario u, DatosCuenta d, String idNuevo) {
		u.setNombre(d.nombre().trim());
		u.setApellidos(d.apellidos().trim());
		u.setCorreo(d.correo().trim());
		u.setTelefono(vacio(d.telefono()) ? null : d.telefono().trim());
		if (idNuevo != null) {
			u.setRfc(RFC.matcher(idNuevo).matches() ? idNuevo : null);
		}
	}

	private void cambiarFoto(Usuario u, MultipartFile foto) {
		if (Archivos.hayArchivo(foto)) {
			String anterior = u.getFotografia();
			u.setFotografia(archivos.guardarImagen(foto));
			archivos.borrar(anterior);
		}
	}

	private static boolean activa(Usuario u) {
		return Objects.equals(u.getEstatus(), 1);
	}

	private static boolean vacio(String s) {
		return s == null || s.isBlank();
	}

	private static void lanzarSiHay(List<String> errores) {
		if (!errores.isEmpty()) {
			throw new DatosInvalidos(errores);
		}
	}
}
