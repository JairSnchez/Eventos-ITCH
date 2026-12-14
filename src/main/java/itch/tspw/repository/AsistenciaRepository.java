package itch.tspw.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.Asistencia;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Integer> {

	// Asistencias de una inscripcion (una por dia)
	List<Asistencia> findByInscripcionId(Integer idInscripcion);

	Optional<Asistencia> findByInscripcionIdAndFecha(Integer idInscripcion, LocalDate fecha);

	List<Asistencia> findByEventoId(Integer idEvento);
}
