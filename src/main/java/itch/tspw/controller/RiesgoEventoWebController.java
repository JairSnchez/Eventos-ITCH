package itch.tspw.controller;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Evento;
import itch.tspw.model.PronosticoDiaEvento;
import itch.tspw.repository.EventoRepository;
import itch.tspw.service.IHorarioService;
import itch.tspw.service.IRiesgoMeteorologicoService;
import itch.tspw.web.Sesion;

// Clima de los eventos al aire libre proximos. Todos ven las alertas;
// consultar y decidir es del organizador del evento y del administrador.
@Controller
@RequestMapping("/clima/eventos")
public class RiesgoEventoWebController {

	@Autowired
	private IRiesgoMeteorologicoService riesgoService;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private IHorarioService horarioService;

	@GetMapping
	public String listar(Model model) {
		LocalDate hoy = LocalDate.now();
		List<Evento> eventos = eventoRepository
				.findByEstadoNotIn(List.of(EstadoEvento.CANCELADO, EstadoEvento.FINALIZADO)).stream()
				.filter(e -> Boolean.TRUE.equals(e.getEsAlAireLibre()) && e.getFechaFin() != null
						&& !e.getFechaFin().isBefore(hoy))
				.sorted(Comparator.comparing(Evento::getFechaInicio))
				.toList();
		Map<Integer, List<PronosticoDiaEvento>> pronosticos = new HashMap<>();
		Map<Integer, Boolean> riesgos = new HashMap<>();
		Map<Integer, Boolean> administra = new HashMap<>();
		Map<Integer, Integer> agendas = new HashMap<>();
		for (Evento ev : eventos) {
			pronosticos.put(ev.getId(), riesgoService.buscarPorEvento(ev.getId()));
			riesgos.put(ev.getId(), riesgoService.tieneRiesgo(ev.getId()));
			administra.put(ev.getId(), Sesion.puedeGestionar(ev));
			horarioService.vigente(ev.getId()).ifPresent(a -> agendas.put(ev.getId(), a.getId()));
		}
		model.addAttribute("eventos", eventos);
		model.addAttribute("pronosticos", pronosticos);
		model.addAttribute("riesgos", riesgos);
		model.addAttribute("administra", administra);
		model.addAttribute("agendas", agendas);
		return "clima/eventosClima";
	}

	@PostMapping("/consultar")
	public String consultar(@RequestParam Integer idEvento, RedirectAttributes attributes) {
		Evento evento = eventoRepository.findById(idEvento).orElse(null);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			attributes.addFlashAttribute("error", evento == null ? "No existe el evento" : Sesion.MSG_EVENTO_AJENO);
			return "redirect:/clima/eventos";
		}
		try {
			String error = riesgoService.revisarEvento(idEvento);
			if (error != null) {
				attributes.addFlashAttribute("error", error);
			} else if (riesgoService.tieneRiesgo(idEvento)) {
				attributes.addFlashAttribute("error",
						"Evento en riesgo por condiciones meteorologicas. Elige que hacer con el evento.");
			} else {
				attributes.addFlashAttribute("msg", "Pronostico consultado: no hay riesgo para " + evento.getTitulo());
			}
		} catch (RuntimeException e) {
			// El servicio del clima no responde: el resto del sistema sigue funcionando
			attributes.addFlashAttribute("error", "No se pudo consultar el clima. Intentalo mas tarde.");
		}
		return "redirect:/clima/eventos";
	}
}
