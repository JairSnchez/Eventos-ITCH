package itch.tspw.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

	Optional<Usuario> findByUsername(String username);

	boolean existsByUsername(String username);

	boolean existsByCorreo(String correo);

	boolean existsByRfc(String rfc);

	List<Usuario> findByRol(RolUsuario rol);

	Optional<Usuario> findByRfc(String rfc);

	// Ultimo acceso: como maximo una actualizacion por minuto
	@Transactional
	@Modifying
	@Query("UPDATE Usuario u SET u.ultimoAcceso = :ahora WHERE u.id = :id "
			+ "AND (u.ultimoAcceso IS NULL OR u.ultimoAcceso < :limite)")
	void registrarAcceso(@Param("id") Integer id, @Param("ahora") LocalDateTime ahora,
			@Param("limite") LocalDateTime limite);
}
