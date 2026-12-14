package itch.tspw.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.ResponseBody;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.AccionOrganizador;
import itch.tspw.model.Evento;
import itch.tspw.model.RegistroClima;
import itch.tspw.repository.EventoRepository;
import itch.tspw.service.IAccionOrganizadorService;
import itch.tspw.service.IClimaService;
import itch.tspw.service.openmeteo.OpenMeteoClient.Lugar;
import itch.tspw.web.Sesion;

// Pantalla web del Modulo de Clima (punto 12).
// El usuario escribe una ciudad. Las coordenadas (latitud/longitud) llegan ocultas cuando eligio una
// sugerencia; si no, se resuelven aqui con el primer resultado de la busqueda.
@Controller
@RequestMapping("/clima")
public class ClimaWebController {

	@Autowired
	private IClimaService climaService;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private IAccionOrganizadorService accionOrganizadorService;

	@GetMapping
	public String pantalla(@RequestParam(required = false) String ciudad,
			@RequestParam(required = false) Double latitud,
			@RequestParam(required = false) Double longitud,
			@RequestParam(required = false) Integer idEvento,
			Model model) {

		model.addAttribute("ciudad", ciudad);
		model.addAttribute("idEvento", idEvento);
		model.addAttribute("eventos", eventoRepository.findAll().stream().filter(Sesion::puedeGestionar).toList());
		
		if (ciudad != null && !ciudad.isBlank()) {
			try {
				// Toda consulta va ligada a un evento propio
				if (idEvento != null && !Sesion.puedeGestionar(eventoRepository.findById(idEvento).orElse(null))) {
					throw new IllegalArgumentException(Sesion.MSG_EVENTO_AJENO);
				}
				if (idEvento == null) {
					throw new IllegalArgumentException("Error. Selecciona un evento para hacer una consulta del clima");
				}
				String nombre = ciudad.trim();
				double lat;
				double lon;
				if (latitud != null && longitud != null) {
					// El usuario eligio una sugerencia: ya tenemos las coordenadas
					lat = latitud;
					lon = longitud;
				} else {
					// Escribio sin elegir: usamos el primer resultado de la busqueda
					List<Lugar> lugares = climaService.buscarLugares(nombre);
					if (lugares.isEmpty()) {
						throw new IllegalArgumentException(
								"No encontre el lugar \"" + nombre + "\". Prueba con el nombre de la ciudad o poblado.");
					}
					Lugar primero = lugares.get(0);
					lat = primero.latitude();
					lon = primero.longitude();
					nombre = primero.etiqueta();
				}

				RegistroClima r = climaService.consultarYGuardar(lat, lon, nombre, idEvento);
				model.addAttribute("clima", r);
				model.addAttribute("ciudad", nombre);
				// Solo se avisa del riesgo si el evento es al aire libre (o si no hay evento asociado)
				boolean avisar = Boolean.TRUE.equals(r.getAlertaRiesgo())
						&& (r.getEvento() == null || Boolean.TRUE.equals(r.getEvento().getEsAlAireLibre()));
				model.addAttribute("avisarRiesgo", avisar);
			} catch (ResponseStatusException e) {
				model.addAttribute("error", e.getReason());
			} catch (IllegalArgumentException e) {
				model.addAttribute("error", e.getMessage());
			}
		}

		model.addAttribute("historial", climaService.historial());
		return "clima/consultarClima";
	}

	public record Sugerencia(String etiqueta, Double latitud, Double longitud, String origen) {
	}

	// Sugerencias para el buscador: primero las ciudades ya consultadas, luego resultados de Open-Meteo
	@GetMapping("/lugares")
	@ResponseBody
	public List<Sugerencia> lugares(@RequestParam(required = false) String q) {
		String texto = q == null ? "" : q.trim();
		if (texto.length() < 2) {
			return List.of();
		}

		Map<String, Sugerencia> sugerencias = new LinkedHashMap<>();
		for (RegistroClima h : climaService.historial()) {
			if (h.getCiudad() != null && h.getCiudad().toLowerCase().contains(texto.toLowerCase())
					&& h.getLatitud() != null && h.getLongitud() != null) {
				sugerencias.putIfAbsent(h.getCiudad().toLowerCase(),
						new Sugerencia(h.getCiudad(), h.getLatitud(), h.getLongitud(), "historial"));
			}
		}
		for (Lugar l : climaService.buscarLugares(texto)) {
			sugerencias.putIfAbsent(l.etiqueta().toLowerCase(),
					new Sugerencia(l.etiqueta(), l.latitude(), l.longitude(), "lugar"));
		}
		return sugerencias.values().stream().limit(8).toList();
	}

	// Mantener o cancelar un evento en riesgo
	@PostMapping("/accion")
	public String accion(@RequestParam Integer idEvento, @RequestParam AccionOrganizador accion,
			RedirectAttributes attributes) {
		String destino = "redirect:/clima/eventos";
		Evento evento = eventoRepository.findById(idEvento).orElse(null);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			attributes.addFlashAttribute("error", evento == null ? "No existe el evento" : Sesion.MSG_EVENTO_AJENO);
			return destino;
		}
		try {
			int avisados = accionOrganizadorService.ejecutar(idEvento, accion);
			attributes.addFlashAttribute("msg", accion == AccionOrganizador.MANTENER
					? "El evento se mantiene."
					: "Evento cancelado. Se aviso a " + avisados + " persona(s).");
		} catch (IllegalArgumentException | IllegalStateException e) {
			attributes.addFlashAttribute("error", e.getMessage());
		}
		return destino;
	}
}
