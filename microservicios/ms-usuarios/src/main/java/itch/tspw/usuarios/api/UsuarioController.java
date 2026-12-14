package itch.tspw.usuarios.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import itch.tspw.usuarios.error.Errores;
import itch.tspw.usuarios.modelo.Usuario;
import itch.tspw.usuarios.repositorio.UsuarioRepository;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarios;

    public UsuarioController(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping("/yo")
    public Dtos.Vista yo(@AuthenticationPrincipal Jwt jwt) {
        return Dtos.Vista.de(buscar(Integer.valueOf(jwt.getSubject())));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Dtos.Vista> todos() {
        return usuarios.findAll().stream().map(Dtos.Vista::de).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.Vista uno(@PathVariable Integer id) {
        return Dtos.Vista.de(buscar(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Dtos.Vista actualizar(@PathVariable Integer id, @Valid @RequestBody Dtos.Cambios datos) {
        Usuario u = buscar(id);
        u.nombre = datos.nombre();
        u.correo = datos.correo();
        u.rol = datos.rol();
        u.activo = datos.activo();
        return Dtos.Vista.de(usuarios.save(u));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Integer id, @AuthenticationPrincipal Jwt jwt) {
        if (id.toString().equals(jwt.getSubject())) {
            throw Errores.invalido("No puedes desactivar tu propia cuenta");
        }
        Usuario u = buscar(id);
        u.activo = false;
        usuarios.save(u);
    }

    private Usuario buscar(Integer id) {
        return usuarios.findById(id).orElseThrow(() -> Errores.noEncontrado("No existe el usuario " + id));
    }
}
