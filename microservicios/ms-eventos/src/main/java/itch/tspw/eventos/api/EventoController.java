package itch.tspw.eventos.api;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import itch.tspw.eventos.error.Errores;
import itch.tspw.eventos.modelo.EstadoEvento;
import itch.tspw.eventos.modelo.Evento;
import itch.tspw.eventos.repositorio.CategoriaRepository;
import itch.tspw.eventos.repositorio.EspacioRepository;
import itch.tspw.eventos.repositorio.EventoRepository;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoRepository eventos;
    private final CategoriaRepository categorias;
    private final EspacioRepository espacios;

    public EventoController(EventoRepository eventos, CategoriaRepository categorias, EspacioRepository espacios) {
        this.eventos = eventos;
        this.categorias = categorias;
        this.espacios = espacios;
    }

    @GetMapping
    public List<Evento> todos() {
        return eventos.findAll(Sort.by("fechaInicio", "horaInicio"));
    }

    @GetMapping("/{id}")
    public Evento uno(@PathVariable Integer id) {
        return eventos.findById(id).orElseThrow(() -> Errores.noEncontrado("No existe el evento " + id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public Evento crear(@Valid @RequestBody DatosEvento datos, @AuthenticationPrincipal Jwt jwt) {
        Evento e = new Evento();
        e.idOrganizador = Integer.valueOf(jwt.getSubject());
        return guardar(e, datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZADOR')")
    public Evento actualizar(@PathVariable Integer id, @Valid @RequestBody DatosEvento datos,
            @AuthenticationPrincipal Jwt jwt) {
        return guardar(propio(id, jwt), datos);
    }

    /** No se borra el registro: el evento queda CANCELADO para conservar el historial de inscripciones. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZADOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable Integer id, @AuthenticationPrincipal Jwt jwt) {
        Evento e = propio(id, jwt);
        e.estado = EstadoEvento.CANCELADO;
        eventos.save(e);
    }

    private Evento propio(Integer id, Jwt jwt) {
        Evento e = uno(id);
        boolean admin = "ADMIN".equals(jwt.getClaimAsString("rol"));
        if (!admin && !jwt.getSubject().equals(String.valueOf(e.idOrganizador))) {
            throw Errores.prohibido("Solo el organizador del evento o el administrador pueden modificarlo");
        }
        return e;
    }

    private Evento guardar(Evento e, DatosEvento d) {
        if (d.fechaFin().isBefore(d.fechaInicio())) {
            throw Errores.invalido("La fecha final no puede ser anterior a la inicial");
        }
        if (d.fechaFin().isBefore(LocalDate.now(ZoneId.of("America/Mexico_City")))) {
            throw Errores.invalido("El evento no puede terminar en el pasado");
        }
        if (!d.horaFin().isAfter(d.horaInicio())) {
            throw Errores.invalido("La hora final debe ser posterior a la inicial");
        }
        var categoria = categorias.findById(d.idCategoria())
                .orElseThrow(() -> Errores.invalido("La categoría indicada no existe"));
        var espacio = espacios.findById(d.idEspacio())
                .orElseThrow(() -> Errores.invalido("El espacio indicado no existe"));
        if (d.cupo() > espacio.capacidad) {
            throw Errores.invalido("El cupo supera la capacidad del espacio (" + espacio.capacidad + ")");
        }
        if (eventos.traslapes(espacio.id, d.fechaInicio(), d.fechaFin(), d.horaInicio(), d.horaFin(), e.id) > 0) {
            throw Errores.invalido("El espacio ya está ocupado en ese horario");
        }
        e.titulo = d.titulo();
        e.descripcion = d.descripcion();
        e.categoria = categoria;
        e.espacio = espacio;
        e.fechaInicio = d.fechaInicio();
        e.fechaFin = d.fechaFin();
        e.horaInicio = d.horaInicio();
        e.horaFin = d.horaFin();
        e.cupo = d.cupo();
        return eventos.save(e);
    }
}
