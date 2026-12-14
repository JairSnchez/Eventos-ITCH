package itch.tspw.usuarios.seguridad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import itch.tspw.usuarios.modelo.Rol;
import itch.tspw.usuarios.modelo.Usuario;
import itch.tspw.usuarios.repositorio.UsuarioRepository;

/** Crea el primer administrador con la contraseña de la variable ADMIN_PASSWORD (nada queda escrito en el código). */
@Configuration
public class CuentaAdministrador {

    @Bean
    PasswordEncoder cifrador() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    ApplicationRunner crearAdministrador(UsuarioRepository usuarios, PasswordEncoder cifrador,
            @Value("${ADMIN_PASSWORD}") String clave) {
        return args -> {
            if (usuarios.existsByRol(Rol.ADMIN)) {
                return;
            }
            Usuario u = new Usuario();
            u.nombre = "Administrador";
            u.correo = "admin@example.com";
            u.username = "admin";
            u.password = cifrador.encode(clave);
            u.rol = Rol.ADMIN;
            usuarios.save(u);
        };
    }
}
