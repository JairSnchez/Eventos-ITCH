package itch.tspw.inscripciones.repositorio;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.inscripciones.modelo.Asistencia;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Integer> {
    boolean existsByInscripcionIdAndFecha(Integer idInscripcion, LocalDate fecha);

    long countByInscripcionId(Integer idInscripcion);

    List<Asistencia> findByInscripcionIdEventoOrderByFechaAscHoraAsc(Integer idEvento);
}
