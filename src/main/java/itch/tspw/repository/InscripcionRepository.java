package itch.tspw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Inscripcion;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Integer> {

	long countByEventoIdAndEstado(Integer idEvento, EstadoInscripcion estado);

	// El registro de una persona en un evento (si hay varios antiguos, el ultimo)
	Optional<Inscripcion> findFirstByEventoIdAndEstudianteIdOrderByIdDesc(Integer idEvento, Integer idEstudiante);

	List<Inscripcion> findByEstudianteIdAndEstadoIn(Integer idEstudiante, java.util.Collection<EstadoInscripcion> estados);

	List<Inscripcion> findByEstadoIn(java.util.Collection<EstadoInscripcion> estados);

	List<Inscripcion> findByEventoIdOrderByFechaInscripcionAsc(Integer idEvento);

	// Inscritos a los que aun no se les envia el recordatorio
	List<Inscripcion> findByEstadoAndRecordatorioEnviadoFalse(EstadoInscripcion estado);

	List<Inscripcion> findByEstudianteIdOrderByFechaInscripcionDesc(Integer idEstudiante);

	// True si la cuenta se ha inscrito alguna vez a algo
	boolean existsByEstudianteUsuarioId(Integer idUsuario);
}
