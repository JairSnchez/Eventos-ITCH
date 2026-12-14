package itch.tspw.service.openmeteo;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import itch.tspw.service.openmeteo.OpenMeteoClient.Pronostico;

class OpenMeteoClientTest {

	private static final String BASE = "https://api.open-meteo.com/v1";

	// Forma de la respuesta de Open-Meteo (con campos extra que deben ignorarse)
	private static final String RESPUESTA = """
			{
			  "latitude": 52.52,
			  "longitude": 13.419998,
			  "timezone": "Europe/Berlin",
			  "current_units": {"temperature_2m": "°C"},
			  "current": {
			    "time": "2022-07-01T01:00",
			    "interval": 900,
			    "temperature_2m": 2.4,
			    "relative_humidity_2m": 82,
			    "weather_code": 63,
			    "wind_speed_10m": 11.9,
			    "wind_gusts_10m": 20.5
			  },
			  "hourly": {
			    "time": ["2022-07-01T00:00", "2022-07-01T01:00", "2022-07-01T02:00"],
			    "precipitation_probability": [10, 65, 90],
			    "temperature_2m": [13.7, 13.3, 12.8]
			  }
			}
			""";

	@Test
	void consultaYMapeaLosCamposUtiles() {
		RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OpenMeteoClient cliente = new OpenMeteoClient(builder.build(), RestClient.builder().build());

		server.expect(requestTo(containsString(BASE + "/forecast?latitude=52.52&longitude=13.41")))
				.andRespond(withSuccess(RESPUESTA, MediaType.APPLICATION_JSON));

		Pronostico p = cliente.obtenerClimaActual(52.52, 13.41);

		server.verify();
		assertEquals(2.4, p.current().temperatura());
		assertEquals(82, p.current().humedadRelativa());
		assertEquals(63, p.current().codigoClima());
		assertEquals(11.9, p.current().velocidadViento());
		assertEquals(20.5, p.current().rafagas());
		assertEquals("2022-07-01T01:00", p.current().time());
		assertEquals(65, p.hourly().probabilidadLluvia().get(1));
	}

	@Test
	void buscaLugaresPorNombre() {
		RestClient.Builder geoBuilder = RestClient.builder().baseUrl("https://geocoding.test/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(geoBuilder).build();
		OpenMeteoClient cliente = new OpenMeteoClient(RestClient.builder().build(), geoBuilder.build());

		server.expect(requestTo(containsString("/search?name=Xalapa")))
				.andRespond(withSuccess("""
						{"results":[{"name":"Xalapa","latitude":19.53124,"longitude":-96.91589,
						 "admin1":"Estado de Veracruz-Llave","country":"México","population":424755}]}
						""", MediaType.APPLICATION_JSON));

		var lugares = cliente.buscarLugares("Xalapa");

		server.verify();
		assertEquals(1, lugares.size());
		assertEquals(19.53124, lugares.get(0).latitude());
		assertEquals("Xalapa, Estado de Veracruz-Llave, México", lugares.get(0).etiqueta());
	}

	@Test
	void busquedaSinResultadosDevuelveListaVacia() {
		RestClient.Builder geoBuilder = RestClient.builder().baseUrl("https://geocoding.test/v1");
		MockRestServiceServer server = MockRestServiceServer.bindTo(geoBuilder).build();
		OpenMeteoClient cliente = new OpenMeteoClient(RestClient.builder().build(), geoBuilder.build());

		// Open-Meteo no incluye "results" cuando no encuentra nada
		server.expect(requestTo(containsString("/search")))
				.andRespond(withSuccess("{\"generationtime_ms\":0.1}", MediaType.APPLICATION_JSON));

		assertEquals(0, cliente.buscarLugares("Zzzzqq").size());
	}

	@Test
	void errorDeOpenMeteoSeConvierteEn502() {
		RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OpenMeteoClient cliente = new OpenMeteoClient(builder.build(), RestClient.builder().build());

		server.expect(requestTo(containsString(BASE + "/forecast")))
				.andRespond(withServerError());

		ResponseStatusException e = assertThrows(ResponseStatusException.class,
				() -> cliente.obtenerClimaActual(0, 0));
		assertEquals(502, e.getStatusCode().value());
	}
}
