package itch.tspw.service.jpa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Evento;
import itch.tspw.model.PronosticoDiaEvento;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.PronosticoDiaEventoRepository;
import itch.tspw.service.INotificacionService;
import itch.tspw.service.IRiesgoMeteorologicoService;
import itch.tspw.service.openmeteo.OpenMeteoClient;
import itch.tspw.service.openmeteo.OpenMeteoClient.Diario;
import itch.tspw.web.DiasEvento;

// Riesgo meteorologico de los eventos al aire libre. Consulta el pronostico de cada dia del evento
// (hasta 15 dias despues de hoy). Si algun dia hay riesgo, el evento pasa a EN_RIESGO y el organizador
// decide que hacer: el sistema NO cancela el evento por su cuenta.
@Service
public class RiesgoMeteorologicoServiceJPA implements IRiesgoMeteorologicoService {

	static final int DIAS_DE_PRONOSTICO = 15;      // Open-Meteo: hoy + 15 dias
	static final int CODIGO_TORMENTA = 95;         // codigo WMO: tormenta electrica (95-99), solo para el texto
	static final int UMBRAL_LLUVIA_PCT = 60;       // probabilidad maxima de precipitacion del dia
	static final double UMBRAL_VIENTO_KMH = 40;    // viento maximo del dia

	private static final DateTimeFormatter FORMATO_DIA = DateTimeFormatter.ofPattern("dd/MM");

	@Autowired
	private OpenMeteoClient openMeteoClient;

	@Autowired
	private PronosticoDiaEventoRepository repoPronostico;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private INotificacionService notificacionService;

	// Lugar de consulta: el campus (application.properties)
	@Value("${app.clima.latitud:17.5515}")
	private double latitud;

	@Value("${app.clima.longitud:-99.5006}")
	private double longitud;

	@Override
	public List<PronosticoDiaEvento> buscarPorEvento(Integer idEvento) {
		return repoPronostico.findByEventoIdOrderByFechaPronosticoAsc(idEvento);
	}

	@Override
	public boolean tieneRiesgo(Integer idEvento) {
		return repoPronostico.countByEventoIdAndRiesgoMeteorologico(idEvento, true) > 0;
	}

	@Override
	public String revisarEvento(Integer idEvento) {
		Evento evento = eventoRepository.findById(idEvento).orElse(null);
		if (evento == null) {
			return "No se encontro el evento";
		}
		if (!Boolean.TRUE.equals(evento.getEsAlAireLibre())) {
			return "El evento " + evento.getTitulo() + " no es al aire libre; el clima no le afecta";
		}
		if (evento.getFechaInicio() == null || evento.getFechaFin() == null) {
			return "El evento no tiene fechas, no se puede consultar el clima";
		}

		// 1) Solo se pide el pronostico de hoy en adelante y hasta 15 dias despues
		LocalDate hoy = LocalDate.now();
		if (evento.getFechaFin().isBefore(hoy)) {
			return "El evento " + evento.getTitulo() + " ya termino; no hay pronostico que consultar";
		}
		LocalDate limite = hoy.plusDays(DIAS_DE_PRONOSTICO);
		LocalDate desde = evento.getFechaInicio().isBefore(hoy) ? hoy : evento.getFechaInicio();
		LocalDate hasta = evento.getFechaFin().isAfter(limite) ? limite : evento.getFechaFin();
		if (desde.isAfter(hasta)) {
			return "Todavia no hay pronostico para " + evento.getTitulo() + ": solo se puede consultar hasta "
					+ DIAS_DE_PRONOSTICO + " dias despues de hoy";
		}

		// 2) Pronostico diario de Open-Meteo (un valor por dia)
		Diario diario;
		try {
			OpenMeteoClient.PronosticoDiario respuesta = openMeteoClient.obtenerPronosticoDiario(latitud, longitud,
					desde, hasta);
			diario = respuesta == null ? null : respuesta.daily();
		} catch (ResponseStatusException e) {
			return "No se pudo consultar el clima: " + e.getReason();
		}
		if (diario == null || diario.time() == null) {
			return "Open-Meteo no regreso pronostico para " + evento.getTitulo();
		}

		// 3) Se borra el pronostico anterior y se guarda el nuevo (solo los dias del evento)
		repoPronostico.deleteAll(repoPronostico.findByEventoIdOrderByFechaPronosticoAsc(idEvento));
		LocalDateTime ahora = LocalDateTime.now();
		boolean hayRiesgo = false;
		StringBuilder diasConRiesgo = new StringBuilder();
		for (int i = 0; i < diario.time().size(); i++) {
			LocalDate dia = LocalDate.parse(diario.time().get(i));
			if (!DiasEvento.esDiaDelEvento(evento, dia)) {
				continue;
			}
			PronosticoDiaEvento p = new PronosticoDiaEvento();
			p.setEvento(evento);
			p.setFechaPronostico(dia);
			p.setTemperaturaMaxima(en(diario.temperaturaMaxima(), i));
			p.setProbabilidadLluvia(en(diario.probabilidadLluvia(), i));
			p.setCondicionClimatica(condicion(en(diario.codigoClima(), i)));
			p.setVelocidadVientoMaxima(en(diario.velocidadViento(), i));
			p.setRafagasMaximas(en(diario.rafagas(), i));
			p.setFechaConsulta(ahora);
			p.setRiesgoMeteorologico(esRiesgoso(p.getProbabilidadLluvia(), p.getVelocidadVientoMaxima()));
			repoPronostico.save(p);
			if (Boolean.TRUE.equals(p.getRiesgoMeteorologico())) {
				hayRiesgo = true;
				diasConRiesgo.append(" ").append(dia.format(FORMATO_DIA)).append(" (")
						.append(p.getCondicionClimatica()).append(", lluvia ").append(p.getProbabilidadLluvia())
						.append("%, viento ").append(p.getVelocidadVientoMaxima()).append(" km/h).");
			}
		}

		// 4) El sistema NO cancela: marca EN_RIESGO y avisa; el organizador decide.
		//    Si el pronostico mejora, el evento vuelve a PROGRAMADO.
		EstadoEvento estado = evento.getEstado();
		if (hayRiesgo && (estado == EstadoEvento.PROGRAMADO || estado == EstadoEvento.REPROGRAMADO
				|| estado == EstadoEvento.CAMBIO_UBICACION)) {
			evento.setEstado(EstadoEvento.EN_RIESGO);
			eventoRepository.save(evento);
			avisarOrganizador(evento, "Evento en riesgo por condiciones meteorologicas",
					"El pronostico para \"" + evento.getTitulo() + "\" indica riesgo:" + diasConRiesgo
							+ " Entra a Riesgo meteorologico para decidir si lo mantienes, lo cambias de lugar, lo reprogramas o lo cancelas.");
		} else if (!hayRiesgo && estado == EstadoEvento.EN_RIESGO) {
			evento.setEstado(EstadoEvento.PROGRAMADO);
			eventoRepository.save(evento);
			avisarOrganizador(evento, "El clima mejoro",
					"El nuevo pronostico para \"" + evento.getTitulo() + "\" ya no indica riesgo. El evento volvio a PROGRAMADO.");
		}
		return null;
	}

	// Revision automatica: cada hora revisa los eventos al aire libre proximos. Si hoy ya se consulto un evento,
	// no se vuelve a pedir (asi se hace una vez al dia por evento).
	@Override
	@Scheduled(fixedDelay = 3_600_000, initialDelay = 60_000)
	public void revisarEventosProximos() {
		LocalDate hoy = LocalDate.now();
		for (Evento ev : eventoRepository.findByEstadoNotIn(List.of(EstadoEvento.CANCELADO, EstadoEvento.FINALIZADO))) {
			if (!Boolean.TRUE.equals(ev.getEsAlAireLibre()) || ev.getFechaInicio() == null || ev.getFechaFin() == null
					|| ev.getFechaFin().isBefore(hoy) || ev.getFechaInicio().isAfter(hoy.plusDays(DIAS_DE_PRONOSTICO))) {
				continue;
			}
			List<PronosticoDiaEvento> guardado = repoPronostico.findByEventoIdOrderByFechaPronosticoAsc(ev.getId());
			if (!guardado.isEmpty() && guardado.get(0).getFechaConsulta().toLocalDate().equals(hoy)) {
				continue;
			}
			String error = revisarEvento(ev.getId());
			if (error != null) {
				System.out.println("Riesgo meteorologico de " + ev.getTitulo() + ": " + error);
			}
		}
	}

	private void avisarOrganizador(Evento evento, String titulo, String mensaje) {
		if (evento.getOrganizadorUsuario() != null) {
			notificacionService.enviar(evento.getOrganizadorUsuario().getId(), titulo, mensaje, TipoNotificacion.SISTEMA);
		}
	}

	// Riesgo: lluvia de 60% o mas, o viento de 40 km/h o mas
	static boolean esRiesgoso(Integer lluvia, Double viento) {
		return (lluvia != null && lluvia >= UMBRAL_LLUVIA_PCT) || (viento != null && viento >= UMBRAL_VIENTO_KMH);
	}

	// Texto del codigo WMO que usa Open-Meteo (weather_code)
	private String condicion(Integer c) {
		if (c == null) {
			return "Desconocido";
		}
		if (c == 0) {
			return "Despejado";
		}
		if (c <= 3) {
			return "Parcialmente nublado";
		}
		if (c >= 45 && c <= 48) {
			return "Niebla";
		}
		if (c >= 51 && c <= 57) {
			return "Llovizna";
		}
		if (c >= 61 && c <= 67) {
			return "Lluvia";
		}
		if (c >= 71 && c <= 77 || c == 85 || c == 86) {
			return "Nieve";
		}
		if (c >= 80 && c <= 82) {
			return "Chubascos";
		}
		if (c >= CODIGO_TORMENTA) {
			return "Tormenta";
		}
		return "Desconocido";
	}

	private static <T> T en(List<T> lista, int i) {
		return lista != null && i < lista.size() ? lista.get(i) : null;
	}
}
