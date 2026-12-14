package itch.tspw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.Constancia;

public interface ConstanciaRepository extends JpaRepository<Constancia, Integer> {

	Optional<Constancia> findByEventoIdAndEstudianteId(Integer idEvento, Integer idEstudiante);

	List<Constancia> findByEventoId(Integer idEvento);

	// Constancias de un usuario (su cuenta vinculada al estudiante), las mas recientes primero
	List<Constancia> findByEstudianteUsuarioIdOrderByFechaEmisionDesc(Integer idUsuario);
}
