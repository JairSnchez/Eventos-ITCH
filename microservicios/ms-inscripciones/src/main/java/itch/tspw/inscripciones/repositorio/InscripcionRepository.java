package itch.tspw.inscripciones.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.inscripciones.modelo.EstadoInscripcion;
import itch.tspw.inscripciones.modelo.Inscripcion;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Integer> {
    Optional<Inscripcion> findByIdEventoAndIdUsuario(Integer idEvento, Integer idUsuario);

    Optional<Inscripcion> findByCodigo(String codigo);

    List<Inscripcion> findByIdUsuarioOrderByFechaDesc(Integer idUsuario);

    List<Inscripcion> findByIdEventoOrderByFecha(Integer idEvento);

    long countByIdEventoAndEstado(Integer idEvento, EstadoInscripcion estado);

    Optional<Inscripcion> findFirstByIdEventoAndEstadoOrderByFecha(Integer idEvento, EstadoInscripcion estado);
}
