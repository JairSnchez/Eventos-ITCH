package itch.tspw.eventos.api;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import itch.tspw.eventos.error.Errores;
import itch.tspw.eventos.modelo.Evento;
import itch.tspw.eventos.repositorio.EventoRepository;

/** Pronóstico de los días de un evento, consultado al API externo Open-Meteo (sin clave). */
@RestController
public class ClimaController {

    public record Dia(LocalDate fecha, double temperaturaMax, int probabilidadLluvia, double vientoMax, boolean riesgo) {
    }

    public record Clima(Integer idEvento, boolean alAireLibre, List<Dia> dias) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(Diario daily) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Diario(List<String> time,
            @JsonProperty("weather_code") List<Integer> codigo,
            @JsonProperty("temperature_2m_max") List<Double> temperatura,
            @JsonProperty("precipitation_probability_max") List<Integer> lluvia,
            @JsonProperty("wind_speed_10m_max") List<Double> viento) {
    }

    private final EventoRepository eventos;
    private final RestClient api = RestClient.create("https://api.open-meteo.com/v1");
    private final double latitud;
    private final double longitud;

    public ClimaController(EventoRepository eventos,
            @Value("${app.clima.latitud:17.5506}") double latitud,
            @Value("${app.clima.longitud:-99.5057}") double longitud) {
        this.eventos = eventos;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    @GetMapping("/api/eventos/{id}/clima")
    public Clima clima(@PathVariable Integer id) {
        Evento e = eventos.findById(id).orElseThrow(() -> Errores.noEncontrado("No existe el evento " + id));
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
        LocalDate limite = hoy.plusDays(15);
        if (e.fechaFin.isBefore(hoy)) {
            throw Errores.invalido("El evento ya terminó");
        }
        if (e.fechaInicio.isAfter(limite)) {
            throw Errores.invalido("Todavía no hay pronóstico para esas fechas");
        }
        LocalDate desde = e.fechaInicio.isBefore(hoy) ? hoy : e.fechaInicio;
        LocalDate hasta = e.fechaFin.isAfter(limite) ? limite : e.fechaFin;
        Diario d = consultar(desde, hasta);
        List<Dia> dias = new ArrayList<>();
        for (int i = 0; i < d.time().size(); i++) {
            int codigo = d.codigo().get(i);
            int lluvia = d.lluvia().get(i) == null ? 0 : d.lluvia().get(i);
            double viento = d.viento().get(i);
            boolean riesgo = codigo >= 95 || lluvia >= 60 || viento >= 40;
            dias.add(new Dia(LocalDate.parse(d.time().get(i)), d.temperatura().get(i), lluvia, viento, riesgo));
        }
        return new Clima(e.id, e.espacio.alAireLibre, dias);
    }

    private Diario consultar(LocalDate desde, LocalDate hasta) {
        try {
            return api.get()
                    .uri(u -> u.path("/forecast")
                            .queryParam("latitude", latitud)
                            .queryParam("longitude", longitud)
                            .queryParam("daily",
                                    "weather_code,temperature_2m_max,precipitation_probability_max,wind_speed_10m_max")
                            .queryParam("start_date", desde)
                            .queryParam("end_date", hasta)
                            .queryParam("timezone", "America/Mexico_City")
                            .build())
                    .retrieve()
                    .body(Respuesta.class)
                    .daily();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "El API del clima no está disponible");
        }
    }
}
