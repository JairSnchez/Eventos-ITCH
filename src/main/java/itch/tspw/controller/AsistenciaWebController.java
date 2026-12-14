package itch.tspw.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Asistencia;
import itch.tspw.model.CodigoQR;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Estudiante;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.MetodoValidacion;
import itch.tspw.repository.AsistenciaRepository;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.service.ICodigoQRService;
import itch.tspw.service.IEventoService;
import itch.tspw.web.Busqueda;
import itch.tspw.web.DiasEvento;
import itch.tspw.web.Sesion;

// Asistencia: pantalla del evento (registro rapido y pase de lista), lectura del QR personal e historial
@Controller
@RequestMapping("/asistencia")
public class AsistenciaWebController {

	// Fila de un inscrito en la pantalla del evento
	public record Fila(Inscripcion inscripcion, int asistidos, boolean cumple, boolean asistioHoy) {
	}

	@Autowired
	private IAsistenciaService asistenciaService;

	@Autowired
	private ICodigoQRService codigoQRService;

	@Autowired
	private AsistenciaRepository asistenciaRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private IEventoService eventoService;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@GetMapping("/mias")
	public String mias(Model model) {
		Estudiante yo = estudianteRepository.findByUsuarioId(Sesion.idActual()).orElse(null);
		model.addAttribute("filas", yo == null ? List.of() : asistenciaService.historial(yo.getId()));
		return "asistencia/misAsistencias";
	}

	// Asistencia de un evento
	@GetMapping("/dias")
	public String dias(@RequestParam(value = "idEvento", required = false) Integer idEvento, Model model) {
		model.addAttribute("listaEvento", eventoService.buscarTodosEventos().stream()
				.filter(Sesion::puedeGestionar).toList());
		if (idEvento == null) {
			return "asistencia/dias";
		}
		Evento evento = eventoService.buscarPorId(idEvento);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			model.addAttribute("error", Sesion.MSG_EVENTO_AJENO);
			return "asistencia/dias";
		}
		LocalDate hoy = LocalDate.now();
		List<Fila> filas = inscripcionRepository.findByEventoIdOrderByFechaInscripcionAsc(idEvento).stream()
				.filter(i -> i.getEstado() == EstadoInscripcion.INSCRITO)
				.map(i -> new Fila(i, asistenciaService.diasAsistidos(evento, i.getId()),
						asistenciaService.cumpleConstancia(evento, i.getId()),
						asistenciaRepository.findByInscripcionIdAndFecha(i.getId(), hoy).isPresent()))
				.toList();
		model.addAttribute("evento", evento);
		model.addAttribute("filas", filas);
		model.addAttribute("totalDias", DiasEvento.dias(evento).size());
		model.addAttribute("minimo", asistenciaService.minimo(evento));
		model.addAttribute("hayEvento", DiasEvento.esDiaDelEvento(evento, hoy));
		model.addAttribute("abierta", asistenciaService.abierta(evento));
		model.addAttribute("diasPasados", Sesion.esAdmin()
				? DiasEvento.dias(evento).stream().filter(d -> d.isBefore(hoy)).toList()
				: List.of());
		model.addAttribute("hoy", hoy);
		model.addAttribute("registros", asistenciaService.buscarPorEvento(idEvento).stream()
				.sorted((a, b) -> b.getFechaHoraEntrada().compareTo(a.getFechaHoraEntrada()))
				.toList());
		return "asistencia/dias";
	}

	// Registro rapido: numero de control o RFC y Enter
	@PostMapping("/rapido")
	public String rapido(@RequestParam Integer idEvento, @RequestParam String control, RedirectAttributes attributes) {
		Evento evento = eventoService.buscarPorId(idEvento);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			attributes.addFlashAttribute("error", Sesion.MSG_EVENTO_AJENO);
			return "redirect:/asistencia/dias";
		}
		try {
			String buscado = control.trim();
			Inscripcion ins = inscripcionRepository.findByEventoIdOrderByFechaInscripcionAsc(idEvento).stream()
					.filter(i -> i.getEstado() == EstadoInscripcion.INSCRITO)
					.filter(i -> coincideControl(i.getEstudiante(), buscado))
					.findFirst()
					.orElseThrow(() -> new IllegalStateException(
							"No hay un inscrito en este evento con el control o RFC " + buscado));
			asistenciaService.registrar(ins.getId(), MetodoValidacion.MANUAL);
			attributes.addFlashAttribute("msg", "Entrada registrada: " + ins.getEstudiante().getNombre());
		} catch (IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return "redirect:/asistencia/dias?idEvento=" + idEvento;
	}

	// Pase de lista: registra a los marcados (fecha distinta de hoy: solo administrador)
	@PostMapping("/lista")
	public String lista(@RequestParam Integer idEvento, @RequestParam(required = false) LocalDate fecha,
						@RequestParam(value = "presente", required = false) List<Integer> presentes,
						RedirectAttributes attributes) {
		Evento evento = eventoService.buscarPorId(idEvento);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			attributes.addFlashAttribute("error", Sesion.MSG_EVENTO_AJENO);
			return "redirect:/asistencia/dias";
		}
		LocalDate dia = fecha != null ? fecha : LocalDate.now();
		if (!dia.equals(LocalDate.now()) && !Sesion.esAdmin()) {
			attributes.addFlashAttribute("error", "Solo el administrador puede capturar un dia pasado");
		} else if (presentes == null) {
			attributes.addFlashAttribute("error", "No marcaste a nadie");
		} else {
			try {
				int n = asistenciaService.registrarLista(evento, dia, presentes);
				attributes.addFlashAttribute("msg", "Asistencias registradas: " + n + ".");
			} catch (IllegalStateException e) {
				attributes.addFlashAttribute("error", e.getMessage());
			}
		}
		return "redirect:/asistencia/dias?idEvento=" + idEvento;
	}

	@PostMapping("/cambiar/{id}")
	public String cambiar(@PathVariable Integer id, @RequestParam Integer idEvento, RedirectAttributes attributes) {
		return corregir(idEvento, attributes, () -> asistenciaService.alternarAsistio(id), "Registro actualizado.");
	}

	@PostMapping("/eliminar/{id}")
	public String eliminar(@PathVariable Integer id, @RequestParam Integer idEvento, RedirectAttributes attributes) {
		return corregir(idEvento, attributes, () -> asistenciaService.eliminar(id), "Registro eliminado.");
	}

	// Lo que abre el QR personal al escanearlo: muestra los datos y pide confirmar
	@GetMapping("/validar/{codigo}")
	public String escaneado(@PathVariable String codigo, Model model) {
		model.addAttribute("codigo", codigo);
		try {
			CodigoQR qr = qrDeMiEvento(codigo);
			model.addAttribute("qr", qr);
		} catch (IllegalArgumentException | IllegalStateException e) {
			model.addAttribute("error", e.getMessage());
		}
		return "codigoqr/acceso";
	}

	@PostMapping("/validar/{codigo}")
	public String confirmar(@PathVariable String codigo, Model model, RedirectAttributes attributes) {
		try {
			qrDeMiEvento(codigo);
			Asistencia asistencia = codigoQRService.validarYRegistrarAsistencia(codigo);
			model.addAttribute("asistencia", asistencia);
			return "codigoqr/resultadoValidacion";
		} catch (IllegalArgumentException | IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
			return "redirect:/asistencia/validar/" + codigo;
		}
	}

	// Lista general
	@GetMapping("/listar")
	public String listar(@RequestParam(value = "q", required = false) String q, Model model) {
		String buscado = Busqueda.limpiar(q);
		List<Asistencia> lista = asistenciaRepository.findAll().stream()
				.filter(a -> Sesion.puedeGestionar(a.getEvento()))
				.filter(a -> Busqueda.coincideId(buscado, a.getId())
						|| Busqueda.coincideTexto(buscado, a.getEvento().getTitulo(), a.getEstudiante().getNombre()))
				.toList();
		model.addAttribute("listaAsistencia", lista);
		model.addAttribute("q", q);
		return "asistencia/listaAsistencia";
	}

	private String corregir(Integer idEvento, RedirectAttributes attributes, Runnable accion, String exito) {
		if (!Sesion.esAdmin()) {
			attributes.addFlashAttribute("error", "Solo el administrador puede corregir la asistencia");
		} else {
			try {
				accion.run();
				attributes.addFlashAttribute("msg", exito);
			} catch (IllegalStateException e) {
				attributes.addFlashAttribute("error", e.getMessage());
			}
		}
		return "redirect:/asistencia/dias?idEvento=" + idEvento;
	}

	private static boolean coincideControl(Estudiante e, String buscado) {
		return buscado.equalsIgnoreCase(e.getMatricula())
				|| (e.getUsuario() != null && buscado.equalsIgnoreCase(e.getUsuario().getUsername()));
	}

	// El QR por su codigo, solo si el evento es del usuario conectado (administrador: cualquiera)
	private CodigoQR qrDeMiEvento(String codigo) {
		CodigoQR qr = codigoQRService.buscarPorCodigo(codigo);
		if (!Sesion.puedeGestionar(qr.getInscripcion().getEvento())) {
			throw new IllegalStateException(Sesion.MSG_EVENTO_AJENO);
		}
		return qr;
	}
}
