package itch.tspw.eventos.api;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.*;

public record DatosEvento(@NotBlank @Size(max = 150) String titulo,
        @Size(max = 500) String descripcion,
        @NotNull Integer idCategoria,
        @NotNull Integer idEspacio,
        @NotNull LocalDate fechaInicio,
        @NotNull LocalDate fechaFin,
        @NotNull LocalTime horaInicio,
        @NotNull LocalTime horaFin,
        @NotNull @Min(1) Integer cupo) {
}
