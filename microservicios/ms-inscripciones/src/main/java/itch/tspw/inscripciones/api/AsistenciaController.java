package itch.tspw.inscripciones.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import itch.tspw.inscripciones.modelo.Asistencia;
import itch.tspw.inscripciones.repositorio.AsistenciaRepository;
import itch.tspw.inscripciones.servicio.InscripcionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/api/asistencias")
@PreAuthorize("hasAnyRole('ADMIN','ORGANIZADOR')")
public class AsistenciaController {

    public record Registro(@NotBlank String codigo) {
    }

    private final InscripcionService servicio;
    private final AsistenciaRepository asistencias;

    public AsistenciaController(InscripcionService servicio, AsistenciaRepository asistencias) {
        this.servicio = servicio;
        this.asistencias = asistencias;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Asistencia registrar(@Valid @RequestBody Registro datos, @AuthenticationPrincipal Jwt jwt) {
        return servicio.registrarAsistencia(datos.codigo().trim(), jwt);
    }

    @GetMapping("/evento/{idEvento}")
    public List<Asistencia> delEvento(@PathVariable Integer idEvento, @AuthenticationPrincipal Jwt jwt) {
        servicio.gestionable(idEvento, jwt);
        return asistencias.findByInscripcionIdEventoOrderByFechaAscHoraAsc(idEvento);
    }
}
