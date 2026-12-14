package itch.tspw.usuarios.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.usuarios.modelo.Rol;
import itch.tspw.usuarios.modelo.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByCorreo(String correo);

    boolean existsByRol(Rol rol);
}
