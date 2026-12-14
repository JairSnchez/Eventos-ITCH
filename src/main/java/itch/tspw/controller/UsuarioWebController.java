package itch.tspw.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Estudiante;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.AsistenciaRepository;
import itch.tspw.repository.ConstanciaRepository;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.repository.NotificacionRepository;
import itch.tspw.repository.SolicitudOrganizadorRepository;
import itch.tspw.repository.SolicitudRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.ICuentaService;
import itch.tspw.service.ICuentaService.DatosCuenta;
import itch.tspw.service.DatosInvalidos;
import itch.tspw.web.Busqueda;
import itch.tspw.web.Sesion;

// Gestion de cuentas: solo ADMINISTRADOR (la regla esta en SecurityConfig).
// Las cuentas nuevas reciben contrasena temporal y deben cambiarla al entrar. Las reglas estan en ICuentaService.
@Controller
@RequestMapping("/usuario")
public class UsuarioWebController {

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private ICuentaService cuentaService;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private ConstanciaRepository constanciaRepository;

	@Autowired
	private AsistenciaRepository asistenciaRepository;

	@Autowired
	private NotificacionRepository notificacionRepository;

	@Autowired
	private SolicitudRepository solicitudRepository;

	@Autowired
	private SolicitudOrganizadorRepository solicitudOrganizadorRepository;

	// Elimina una cuenta solo si no tiene historial (inscripciones, asistencias, constancias o eventos).
	// Si lo tiene, hay que desactivarla: asi se conserva el historial.
	@PostMapping("/eliminar/{id}")
	@Transactional
	public String eliminar(@PathVariable Integer id, RedirectAttributes attributes) {
		Usuario u = usuarioRepository.findById(id).orElse(null);
		if (u == null) {
			attributes.addFlashAttribute("error", "La cuenta no existe");
			return "redirect:/usuario/listar";
		}
		if (esMiCuenta(u)) {
			attributes.addFlashAttribute("error", "No puedes eliminar tu propia cuenta");
			return "redirect:/usuario/listar";
		}
		Estudiante est = estudianteRepository.findByUsuarioId(id).orElse(null);
		boolean organiza = eventoRepository.findAll().stream()
				.anyMatch(e -> e.getOrganizadorUsuario() != null && e.getOrganizadorUsuario().getId().equals(id));
		boolean tieneHistorial = organiza || (est != null && (
				!inscripcionRepository.findByEstudianteIdOrderByFechaInscripcionDesc(est.getId()).isEmpty()
				|| !constanciaRepository.findByEstudianteUsuarioIdOrderByFechaEmisionDesc(id).isEmpty()
				|| asistenciaRepository.findAll().stream()
						.anyMatch(a -> a.getEstudiante() != null && a.getEstudiante().getId().equals(est.getId()))));
		if (tieneHistorial) {
			attributes.addFlashAttribute("error", "No se puede eliminar: la cuenta tiene inscripciones, asistencias, "
					+ "constancias o eventos. Desactivala en su lugar.");
			return "redirect:/usuario/listar";
		}

		// Sin historial: se borran sus avisos y solicitudes, y se quita la referencia de quien resolvio solicitudes
		notificacionRepository.deleteAll(notificacionRepository.findByUsuarioIdOrderByFechaEnvioDesc(id));
		solicitudRepository.deleteAll(solicitudRepository.findByUsuarioIdOrderByFechaSolicitudDesc(id));
		solicitudOrganizadorRepository.deleteAll(solicitudOrganizadorRepository.findByUsuarioIdOrderByFechaSolicitudDesc(id));
		solicitudRepository.findAll().stream()
				.filter(s -> s.getResueltaPor() != null && s.getResueltaPor().getId().equals(id))
				.forEach(s -> {
					s.setResueltaPor(null);
					solicitudRepository.save(s);
				});
		if (est != null) {
			estudianteRepository.delete(est);
		}
		usuarioRepository.delete(u);
		attributes.addFlashAttribute("msg", "Cuenta eliminada");
		return "redirect:/usuario/listar";
	}

	// Lista con buscador por nombre, apellidos o identificador
	@GetMapping("/listar")
	public String listar(@RequestParam(required = false) String q, Model model) {
		String buscado = Busqueda.limpiar(q);
		Map<Integer, Estudiante> porUsuario = new HashMap<>();
		for (Estudiante e : estudianteRepository.findAll()) {
			if (e.getUsuario() != null) {
				porUsuario.put(e.getUsuario().getId(), e);
			}
		}
		model.addAttribute("listaUsuario", usuarioRepository.findAll().stream()
				.filter(u -> Busqueda.coincideTexto(buscado, u.getNombreCompleto(), u.getUsername(),
						porUsuario.containsKey(u.getId()) ? porUsuario.get(u.getId()).getMatricula() : null))
				.toList());
		model.addAttribute("estudiantePorUsuario", porUsuario);
		model.addAttribute("idPropio", Sesion.idActual());
		model.addAttribute("q", q);
		return "usuario/listaUsuario";
	}

	// El mismo formulario sirve para crear y editar
	@GetMapping("/nuevo")
	public String nuevo(Model model) {
		return formulario(model, null, new DatosCuenta("", "", "", "", "", "", null));
	}

	@GetMapping("/editar/{id}")
	public String editar(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Usuario u = usuarioRepository.findById(id).orElse(null);
		if (u == null) {
			attributes.addFlashAttribute("error", "La cuenta no existe");
			return "redirect:/usuario/listar";
		}
		return formulario(model, u, new DatosCuenta(u.getUsername(), u.getNombre(), u.getApellidos(), u.getCorreo(),
				u.getTelefono(), "", u.getRol()));
	}

	@PostMapping("/guardar")
	public String guardar(@RequestParam(required = false) Integer id, @RequestParam String identificador,
			@RequestParam String nombre, @RequestParam String apellidos, @RequestParam String correo,
			@RequestParam(required = false) String telefono, @RequestParam(required = false) String password,
			@RequestParam(required = false) RolUsuario rol, @RequestParam(required = false) MultipartFile foto,
			Model model, RedirectAttributes attributes) {
		Usuario actual = id == null ? null : usuarioRepository.findById(id).orElse(null);
		boolean esPropia = actual != null && esMiCuenta(actual);
		// El rol propio llega bloqueado en el formulario
		DatosCuenta datos = new DatosCuenta(identificador, nombre, apellidos, correo, telefono, password,
				esPropia && rol == null ? actual.getRol() : rol);
		try {
			if (id == null) {
				cuentaService.crear(datos, foto);
				attributes.addFlashAttribute("msg", "Cuenta creada. El usuario debera cambiar su contrasena al entrar.");
			} else {
				cuentaService.actualizar(id, datos, foto, esPropia);
				attributes.addFlashAttribute("msg", "Datos de la cuenta actualizados");
			}
			return "redirect:/usuario/listar";
		} catch (DatosInvalidos e) {
			model.addAttribute("errores", e.getErrores());
			return formulario(model, actual, datos);
		}
	}

	private String formulario(Model model, Usuario cuenta, DatosCuenta datos) {
		model.addAttribute("cuenta", cuenta);
		model.addAttribute("datos", datos);
		model.addAttribute("roles", RolUsuario.values());
		model.addAttribute("esPropia", cuenta != null && esMiCuenta(cuenta));
		return "usuario/formUsuario";
	}

	// Da de baja o activa una cuenta. Una cuenta dada de baja no puede iniciar sesion.
	@PostMapping("/estatus/{id}")
	public String cambiarEstatus(@PathVariable Integer id, RedirectAttributes attributes) {
		Usuario u = usuarioRepository.findById(id).orElse(null);
		if (u == null) {
			attributes.addFlashAttribute("error", "La cuenta no existe");
			return "redirect:/usuario/listar";
		}
		if (esMiCuenta(u)) {
			attributes.addFlashAttribute("error", "No puedes dar de baja tu propia cuenta");
			return "redirect:/usuario/listar";
		}
		boolean activa = u.getEstatus() != null && u.getEstatus() == 1;
		u.setEstatus(activa ? 0 : 1);
		usuarioRepository.save(u);
		attributes.addFlashAttribute("msg", activa ? "Cuenta dada de baja" : "Cuenta activada");
		return "redirect:/usuario/listar";
	}

	private boolean esMiCuenta(Usuario u) {
		return Sesion.esDe(u);
	}
}
