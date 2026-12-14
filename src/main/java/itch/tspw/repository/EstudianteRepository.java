package itch.tspw.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.Estudiante;

public interface EstudianteRepository extends JpaRepository<Estudiante, Integer> {

	boolean existsByMatricula(String matricula);

	Optional<Estudiante> findByUsuarioId(Integer idUsuario);

	Optional<Estudiante> findByMatricula(String matricula);
}
