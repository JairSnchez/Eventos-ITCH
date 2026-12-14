package itch.tspw.inscripciones.cliente;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Parte de la respuesta de ms-eventos que este servicio necesita. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventoRemoto(Integer id, String titulo, Integer idOrganizador, LocalDate fechaInicio,
        LocalDate fechaFin, LocalTime horaFin, Integer cupo, String estado) {
}
