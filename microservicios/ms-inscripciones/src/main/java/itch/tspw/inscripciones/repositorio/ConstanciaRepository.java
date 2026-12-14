package itch.tspw.inscripciones.repositorio;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.inscripciones.modelo.Constancia;

public interface ConstanciaRepository extends JpaRepository<Constancia, Integer> {
    Optional<Constancia> findByInscripcionId(Integer idInscripcion);
}
