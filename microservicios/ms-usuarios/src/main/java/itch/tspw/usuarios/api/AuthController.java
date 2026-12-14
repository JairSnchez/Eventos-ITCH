package itch.tspw.usuarios.api;

import java.time.Instant;

import javax.crypto.SecretKey;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import itch.tspw.usuarios.error.Errores;
import itch.tspw.usuarios.modelo.Rol;
import itch.tspw.usuarios.modelo.Usuario;
import itch.tspw.usuarios.repositorio.UsuarioRepository;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final long DURACION = 4 * 60 * 60;

    private final UsuarioRepository usuarios;
    private final PasswordEncoder cifrador;
    private final JwtEncoder jwt;

    public AuthController(UsuarioRepository usuarios, PasswordEncoder cifrador, SecretKey clave) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.jwt = NimbusJwtEncoder.withSecretKey(clave).algorithm(MacAlgorithm.HS256).build();
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.Vista registrar(@Valid @RequestBody Dtos.Registro datos) {
        Rol rol = datos.rol() == null ? Rol.ESTUDIANTE : datos.rol();
        if (rol != Rol.ESTUDIANTE && rol != Rol.DOCENTE) {
            throw Errores.invalido("Solo puedes registrarte como ESTUDIANTE o DOCENTE");
        }
        if (usuarios.existsByUsername(datos.username())) {
            throw Errores.invalido("El nombre de usuario ya existe");
        }
        if (usuarios.existsByCorreo(datos.correo())) {
            throw Errores.invalido("El correo ya está registrado");
        }
        Usuario u = new Usuario();
        u.nombre = datos.nombre();
        u.correo = datos.correo();
        u.username = datos.username();
        u.password = cifrador.encode(datos.password());
        u.rol = rol;
        return Dtos.Vista.de(usuarios.save(u));
    }

    @PostMapping("/login")
    public Dtos.Token entrar(@Valid @RequestBody Dtos.Login datos) {
        Usuario u = usuarios.findByUsername(datos.username())
                .filter(x -> x.activo && cifrador.matches(datos.password(), x.password))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Usuario o contraseña incorrectos"));
        Instant ahora = Instant.now();
        JwtClaimsSet contenido = JwtClaimsSet.builder()
                .subject(u.id.toString())
                .claim("usuario", u.username)
                .claim("nombre", u.nombre)
                .claim("rol", u.rol.name())
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(DURACION))
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), contenido))
                .getTokenValue();
        return new Dtos.Token(token, DURACION, Dtos.Vista.de(u));
    }
}
