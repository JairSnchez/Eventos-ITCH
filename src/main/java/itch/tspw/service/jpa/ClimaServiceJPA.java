package itch.tspw.service.jpa;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import itch.tspw.model.Evento;
import itch.tspw.model.RegistroClima;
import itch.tspw.repository.ClimaRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.service.IClimaService;
import itch.tspw.service.openmeteo.OpenMeteoClient;
import itch.tspw.service.openmeteo.OpenMeteoClient.Actual;
import itch.tspw.service.openmeteo.OpenMeteoClient.Pronostico;

// Punto 12: Clima. Cualquiera de estos umbrales marca alertaRiesgo = true.
@Service
public class ClimaServiceJPA implements IClimaService {

	static final int UMBRAL_LLUVIA_PCT = 60;      // probabilidad de precipitacion
	static final double UMBRAL_VIENTO_KMH = 40;   // viento sostenido

	// Descripciones de los codigos WMO que usa Open-Meteo (weather_code)
	private static final Map<Integer, String> CONDICIONES = Map.ofEntries(
			Map.entry(0, "Despejado"),
			Map.entry(1, "Mayormente despejado"),
			Map.entry(2, "Parcialmente nublado"),
			Map.entry(3, "Nublado"),
			Map.entry(45, "Niebla"),
			Map.entry(48, "Niebla con escarcha"),
			Map.entry(51, "Llovizna ligera"),
			Map.entry(53, "Llovizna moderada"),
			Map.entry(55, "Llovizna intensa"),
			Map.entry(61, "Lluvia ligera"),
			Map.entry(63, "Lluvia moderada"),
			Map.entry(65, "Lluvia intensa"),
			Map.entry(71, "Nieve ligera"),
			Map.entry(73, "Nieve moderada"),
			Map.entry(75, "Nieve intensa"),
			Map.entry(80, "Chubascos ligeros"),
			Map.entry(81, "Chubascos moderados"),
			Map.entry(82, "Chubascos fuertes"),
			Map.entry(95, "Tormenta"),
			Map.entry(96, "Tormenta con granizo ligero"),
			Map.entry(99, "Tormenta con granizo fuerte"));

	@Autowired
	private OpenMeteoClient openMeteoClient;

	@Autowired
	private ClimaRepository climaRepository;

	@Autowired
	private EventoRepository eventoRepository;

	@Override
	public RegistroClima consultarYGuardar(double latitud, double longitud, String ciudad, Integer idEvento) {
		Evento evento = null;
		if (idEvento != null) {
			evento = eventoRepository.findById(idEvento)
					.orElseThrow(() -> new IllegalArgumentException("No existe el evento con id " + idEvento));
		}

		Pronostico p = openMeteoClient.obtenerClimaActual(latitud, longitud);
		Actual actual = p.current();
		if (actual == null) {
			throw new IllegalStateException("Open-Meteo no devolvio el clima actual");
		}
		Integer lluvia = probabilidadLluviaActual(p, actual.time());

		RegistroClima r = new RegistroClima();
		r.setEvento(evento);
		r.setCiudad(ciudad);
		r.setLatitud(latitud);
		r.setLongitud(longitud);
		r.setFechaConsulta(LocalDateTime.now());
		r.setTemperatura(actual.temperatura());
		r.setProbabilidadLluvia(lluvia);
		r.setCondicionClimatica(CONDICIONES.getOrDefault(actual.codigoClima(), "Desconocido"));
		r.setVelocidadViento(actual.velocidadViento());
		r.setAlertaRiesgo(esAlertaDeRiesgo(actual, lluvia));

		return climaRepository.save(r);
	}

	@Override
	public List<RegistroClima> historial() {
		return climaRepository.findAllByOrderByFechaConsultaDesc();
	}

	@Override
	public List<OpenMeteoClient.Lugar> buscarLugares(String texto) {
		return openMeteoClient.buscarLugares(texto);
	}

	// La probabilidad de lluvia viene por hora: se toma la de la hora actual (o la primera si no coincide)
	private Integer probabilidadLluviaActual(Pronostico p, String horaActual) {
		if (p.hourly() == null || p.hourly().time() == null || p.hourly().probabilidadLluvia() == null) {
			return null;
		}
		int indice = p.hourly().time().indexOf(horaActual);
		List<Integer> valores = p.hourly().probabilidadLluvia();
		if (indice < 0) {
			indice = 0;
		}
		return indice < valores.size() ? valores.get(indice) : null;
	}

	private boolean esAlertaDeRiesgo(Actual a, Integer lluvia) {
		return (lluvia != null && lluvia >= UMBRAL_LLUVIA_PCT)
				|| (a.velocidadViento() != null && a.velocidadViento() >= UMBRAL_VIENTO_KMH);
	}
}
