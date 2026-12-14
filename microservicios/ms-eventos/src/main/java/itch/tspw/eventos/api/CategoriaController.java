package itch.tspw.eventos.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import itch.tspw.eventos.error.Errores;
import itch.tspw.eventos.modelo.Categoria;
import itch.tspw.eventos.repositorio.CategoriaRepository;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CategoriaRepository repositorio;

    public CategoriaController(CategoriaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public List<Categoria> todos() {
        return repositorio.findAll();
    }

    @GetMapping("/{id}")
    public Categoria uno(@PathVariable Integer id) {
        return repositorio.findById(id).orElseThrow(() -> Errores.noEncontrado("No existe la categoría " + id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public Categoria crear(@Valid @RequestBody Categoria datos) {
        datos.id = null;
        return repositorio.save(datos);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Categoria actualizar(@PathVariable Integer id, @Valid @RequestBody Categoria datos) {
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
