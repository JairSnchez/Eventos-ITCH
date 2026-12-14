package itch.tspw.eventos.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import itch.tspw.eventos.error.Errores;
import itch.tspw.eventos.modelo.Espacio;
import itch.tspw.eventos.repositorio.EspacioRepository;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/espacios")
public class EspacioController {

    private final EspacioRepository repositorio;

    public EspacioController(EspacioRepository repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public List<Espacio> todos() {
        return repositorio.findAll();
    }

    @GetMapping("/{id}")
    public Espacio uno(@PathVariable Integer id) {
        return repositorio.findById(id).orElseThrow(() -> Errores.noEncontrado("No existe el espacio " + id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public Espacio crear(@Valid @RequestBody Espacio datos) {
        datos.id = null;
        return repositorio.save(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Espacio actualizar(@PathVariable Integer id, @Valid @RequestBody Espacio datos) {
        uno(id);
        datos.id = id;
        return repositorio.save(datos);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable Integer id) {
        repositorio.delete(uno(id));
    }
}
