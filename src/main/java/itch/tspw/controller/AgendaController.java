package itch.tspw.controller;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Agenda;
import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.model.Evento;
import itch.tspw.service.DatosInvalidos;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.IEspacioService;
import itch.tspw.service.IEventoService;
import itch.tspw.service.IHorarioService;
import itch.tspw.service.IHorarioService.DatosHorario;
import itch.tspw.web.DiasEvento;
import itch.tspw.web.ReglasAgenda;
import itch.tspw.web.Sesion;

@Controller
@RequestMapping("/agenda")
public class AgendaController {

	// Un dia efectivo del horario, para el detalle
	public record DiaHorario(LocalDate fecha, String nombre, boolean finDeSemana) {
	}

	@Autowired
	private IAgendaService agendaService;

	@Autowired
	private IHorarioService horarioService;

	@Autowired
	private IEventoService eventoService;

	@Autowired
	private IEspacioService espacioService;

	@GetMapping("/listaragenda")
	public String listarAgenda(Model model) {
		return lista(model, agendaService.buscarTodasAgendas());
	}

	private String lista(Model model, List<Agenda> agendas) {
		// El organizador solo ve la agenda de sus propios eventos; el administrador ve toda
		List<Agenda> visibles = agendas.stream().filter(a -> Sesion.puedeGestionar(a.getEvento())).toList();
		Map<Integer, Integer> dias = new HashMap<>();
		visibles.forEach(a -> dias.put(a.getId(), diasDe(a).size()));
		model.addAttribute("listaAgenda", visibles);
		model.addAttribute("dias", dias);
		return "agenda/listaAgenda";
	}

	@GetMapping("/crearagenda")
	public String crearAgenda(@RequestParam(required = false) Integer idEvento, Model model) {
		Evento evento = idEvento == null ? null : eventoService.buscarPorId(idEvento);
		Integer idEspacio = evento != null && evento.getEspacio() != null ? evento.getEspacio().getId() : null;
		return formulario(model, null, new DatosHorario(null, idEvento, idEspacio, null, null, null, null, false,
				EstadoDisponibilidad.OCUPADO));
	}

	@GetMapping("/editaragenda/{id}")
	public String editarAgenda(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Agenda a = agendaService.buscarPorId(id);
		if (!gestionable(a)) {
			return agendaAjena(attributes);
		}
		return formulario(model, a, new DatosHorario(a.getId(), a.getEvento().getId(), a.getEspacio().getId(), a.getFecha(),
				a.getFechaFinEfectiva(), a.getHoraInicio(), a.getHoraFin(), a.getPermitirFinDeSemana(),
				a.getEstadoDisponibilidad()));
	}

	@PostMapping("/guardar")
	public String guardarAgenda(@ModelAttribute("captura") DatosHorario d, Model model, RedirectAttributes attributes) {
		Agenda anterior = d.id() == null ? null : agendaService.buscarPorId(d.id());
		if (d.id() != null && !gestionable(anterior)) {
			return agendaAjena(attributes);
		}
		if (anterior == null && d.idEvento() != null) {
			Evento evento = eventoService.buscarPorId(d.idEvento());
			if (evento != null && !Sesion.puedeGestionar(evento)) {
				return agendaAjena(attributes);
			}
		}
		// Los fines de semana solo los autoriza el administrador; el organizador conserva lo que habia
		if (!Sesion.esAdmin()) {
			d = new DatosHorario(d.id(), d.idEvento(), d.idEspacio(), d.fecha(), d.fechaFin(), d.horaInicio(), d.horaFin(),
					anterior != null && anterior.getPermitirFinDeSemana(), d.estadoDisponibilidad());
		}
		try {
			attributes.addFlashAttribute("msg", horarioService.guardar(d));
			return "redirect:/agenda/listaragenda";
		} catch (DatosInvalidos e) {
			model.addAttribute("errores", e.getErrores());
			return formulario(model, d.id() == null ? null : agendaService.buscarPorId(d.id()), d);
		}
	}

	private String formulario(Model model, Agenda agenda, DatosHorario datos) {
		// Al crear: solo eventos propios, sin horario y abiertos. Al editar el evento queda fijo.
		List<Evento> eventos = agenda != null ? List.of(agenda.getEvento())
				: eventoService.buscarEventosAgendables().stream()
						.filter(Sesion::puedeGestionar)
						.filter(e -> horarioService.vigente(e.getId()).isEmpty())
						.toList();
		List<Espacio> espacios = new ArrayList<>(espacioService.buscarEspaciosReservables());
		if (agenda != null && espacios.stream().noneMatch(e -> e.getId().equals(agenda.getEspacio().getId()))) {
			espacios.add(agenda.getEspacio());
		}
		model.addAttribute("datos", datos);
		model.addAttribute("listaEvento", eventos);
		model.addAttribute("listaEspacio", espacios);
		return "agenda/formAgenda";
	}

	@GetMapping("/detalle/{id}")
	public String detalleAgenda(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Agenda agenda = agendaService.buscarPorId(id);
		if (!gestionable(agenda)) {
			return agendaAjena(attributes);
		}
		Locale es = Locale.forLanguageTag("es-MX");
		model.addAttribute("agenda", agenda);
		model.addAttribute("diasHorario", diasDe(agenda).stream()
				.map(d -> new DiaHorario(d, d.getDayOfWeek().getDisplayName(TextStyle.FULL, es), ReglasAgenda.esFinDeSemana(d)))
				.toList());
		return "agenda/detalleAgenda";
	}

	@PostMapping("/eliminar/{id}")
	public String eliminarAgenda(@PathVariable Integer id, RedirectAttributes attributes) {
		Agenda agenda = agendaService.buscarPorId(id);
		if (!gestionable(agenda)) {
			return agendaAjena(attributes);
		}
		try {
			horarioService.eliminar(agenda);
			attributes.addFlashAttribute("msg", "Horario eliminado correctamente");
		} catch (DatosInvalidos e) {
			attributes.addFlashAttribute("msg", e.getMessage());
		}
		return "redirect:/agenda/listaragenda";
	}

	// Seis criterios que se combinan: fecha exacta, rango de fechas, en curso a las, inicia entre horas,
	// nombre del evento y espacio. Un rango invertido se intercambia.
	@GetMapping("/buscar")
	public String buscarAgenda(@RequestParam(required = false) String texto, @RequestParam(required = false) String lugar,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime aLas,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin,
			Model model) {
		if (fechaInicio != null && fechaFin != null && fechaInicio.isAfter(fechaFin)) {
			LocalDate t = fechaInicio;
			fechaInicio = fechaFin;
			fechaFin = t;
		}
		if (horaInicio != null && horaFin != null && horaInicio.isAfter(horaFin)) {
			LocalTime t = horaInicio;
			horaInicio = horaFin;
			horaFin = t;
		}
		List<Agenda> resultado = agendaService.buscarFiltrado(limpio(texto), limpio(lugar), fecha, fechaInicio, fechaFin,
				horaInicio, horaFin, aLas);
		model.addAttribute("busqueda", true);
		model.addAttribute("texto", texto);
		model.addAttribute("lugar", lugar);
		model.addAttribute("fecha", fecha);
		model.addAttribute("fechaInicio", fechaInicio);
		model.addAttribute("fechaFin", fechaFin);
		model.addAttribute("aLas", aLas);
		model.addAttribute("horaInicio", horaInicio);
		model.addAttribute("horaFin", horaFin);
		return lista(model, resultado);
	}

	private static List<LocalDate> diasDe(Agenda a) {
		return DiasEvento.efectivos(a.getFecha(), a.getFechaFinEfectiva(), a.getPermitirFinDeSemana());
	}

	private static String limpio(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}

	private static boolean gestionable(Agenda agenda) {
		return agenda != null && Sesion.puedeGestionar(agenda.getEvento());
	}

	private static String agendaAjena(RedirectAttributes attributes) {
		attributes.addFlashAttribute("msg", Sesion.MSG_EVENTO_AJENO);
		return "redirect:/agenda/listaragenda";
	}
}
