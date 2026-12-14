package itch.tspw.controller;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Evento;
import itch.tspw.service.IEventoService;

// Pagina publica: eventos vigentes (de hoy en adelante), sin iniciar sesion. Los cancelados se ocultan.
@Controller
@RequestMapping("/publico")
public class PublicoController {

	@Autowired
	private IEventoService eventoService;

	@GetMapping("/eventos")
	public String eventos(Model model) {
		LocalDate hoy = LocalDate.now();
		List<Evento> vigentes = eventoService.buscarTodosEventos().stream()
				.filter(e -> e.getEstado() != EstadoEvento.CANCELADO)
				.filter(e -> e.getFechaFin() != null && !e.getFechaFin().isBefore(hoy))
				.sorted(Comparator.comparing(Evento::getFechaInicio,
								Comparator.nullsLast(Comparator.naturalOrder()))
						.thenComparing(Evento::getHoraInicio, Comparator.nullsLast(Comparator.naturalOrder())))
				.toList();
		model.addAttribute("listaEvento", vigentes);
		return "publico/listaEventos";
	}
}
