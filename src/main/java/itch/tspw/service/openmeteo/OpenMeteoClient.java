package itch.tspw.service.openmeteo;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// Cliente de Open-Meteo (https://open-meteo.com): API publica, sin API key.
// Usa RestClient y solo mapea los campos que necesita la aplicacion.
@Component
public class OpenMeteoClient {

	private final RestClient restClient;
	private final RestClient geocodingClient;

	@Autowired
	public OpenMeteoClient(@Value("${openmeteo.base-url:https://api.open-meteo.com/v1}") String baseUrl,
			@Value("${openmeteo.geocoding-url:https://geocoding-api.open-meteo.com/v1}") String geocodingUrl) {
		this(RestClient.builder().baseUrl(baseUrl).build(),
				RestClient.builder().baseUrl(geocodingUrl).build());
	}

	// Constructor para pruebas (permite inyectar RestClient simulados)
	OpenMeteoClient(RestClient restClient, RestClient geocodingClient) {
		this.restClient = restClient;
		this.geocodingClient = geocodingClient;
	}

	// Busca ciudades y poblados por nombre (geocodificacion de Open-Meteo, sin API key).
	// Cubre localidades, no negocios ni direcciones exactas.
	public List<Lugar> buscarLugares(String nombre) {
		try {
			RespuestaGeocodificacion r = geocodingClient.get()
					.uri(uri -> uri.path("/search")
							.queryParam("name", nombre)
							.queryParam("count", 5)
							.queryParam("language", "es")
							.queryParam("format", "json")
							.build())
					.retrieve()
					.body(RespuestaGeocodificacion.class);
			return r == null || r.results() == null ? List.of() : r.results();
		} catch (RestClientResponseException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"Open-Meteo (geocodificacion) respondio con error HTTP " + e.getStatusCode().value());
		} catch (RestClientException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"No se pudo conectar con Open-Meteo (geocodificacion): " + e.getMessage());
		}
	}

	public Pronostico obtenerClimaActual(double latitud, double longitud) {
		try {
			return restClient.get()
					.uri(uri -> uri.path("/forecast")
							.queryParam("latitude", latitud)
							.queryParam("longitude", longitud)
							.queryParam("current", "temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,wind_gusts_10m")
							.queryParam("hourly", "precipitation_probability")
							.queryParam("forecast_days", 1)
							.queryParam("timezone", "auto")
							.build())
					.retrieve()
					.body(Pronostico.class);
		} catch (RestClientResponseException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"Open-Meteo respondio con error HTTP " + e.getStatusCode().value());
		} catch (RestClientException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"No se pudo conectar con Open-Meteo: " + e.getMessage());
		}
	}

	// Pronostico diario de varios dias (desde..hasta, incluidos): un valor por dia en cada lista
	public PronosticoDiario obtenerPronosticoDiario(double latitud, double longitud, LocalDate desde, LocalDate hasta) {
		try {
			return restClient.get()
					.uri(uri -> uri.path("/forecast")
							.queryParam("latitude", latitud)
							.queryParam("longitude", longitud)
							.queryParam("daily", "weather_code,temperature_2m_max,precipitation_probability_max,"
									+ "wind_speed_10m_max,wind_gusts_10m_max")
							.queryParam("start_date", desde.toString())
							.queryParam("end_date", hasta.toString())
							.queryParam("timezone", "auto")
							.build())
					.retrieve()
					.body(PronosticoDiario.class);
		} catch (RestClientResponseException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"Open-Meteo respondio con error HTTP " + e.getStatusCode().value());
		} catch (RestClientException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"No se pudo conectar con Open-Meteo: " + e.getMessage());
		}
	}

	// ---- Solo los campos que usa la aplicacion (el resto del JSON se ignora) ----

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Pronostico(Actual current, Horario hourly) {
	}

	// Valores actuales. Unidades por defecto: temperatura en °C, viento en km/h.
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Actual(
			String time,
			@JsonProperty("temperature_2m") Double temperatura,
			@JsonProperty("relative_humidity_2m") Integer humedadRelativa,
			@JsonProperty("weather_code") Integer codigoClima,
			@JsonProperty("wind_speed_10m") Double velocidadViento,
			@JsonProperty("wind_gusts_10m") Double rafagas) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record RespuestaGeocodificacion(List<Lugar> results) {
	}

	// Un lugar encontrado por nombre. admin1 = estado/region, country = pais.
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Lugar(String name, Double latitude, Double longitude, String admin1, String country) {

		// Texto para mostrar en el buscador, por ejemplo "Xalapa, Estado de Veracruz-Llave, Mexico"
		public String etiqueta() {
			StringBuilder sb = new StringBuilder(name);
			if (admin1 != null && !admin1.isBlank()) {
				sb.append(", ").append(admin1);
			}
			if (country != null && !country.isBlank()) {
				sb.append(", ").append(country);
			}
			return sb.toString();
		}
	}

	// Pronostico diario: cada lista tiene un valor por dia; "time" son las fechas (yyyy-MM-dd)
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record PronosticoDiario(Diario daily) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Diario(
			List<String> time,
			@JsonProperty("weather_code") List<Integer> codigoClima,
			@JsonProperty("temperature_2m_max") List<Double> temperaturaMaxima,
			@JsonProperty("precipitation_probability_max") List<Integer> probabilidadLluvia,
			@JsonProperty("wind_speed_10m_max") List<Double> velocidadViento,
			@JsonProperty("wind_gusts_10m_max") List<Double> rafagas) {
	}

	// Serie por hora; se usa para tomar la probabilidad de lluvia de la hora actual
	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Horario(
			List<String> time,
			@JsonProperty("precipitation_probability") List<Integer> probabilidadLluvia) {
	}
}
