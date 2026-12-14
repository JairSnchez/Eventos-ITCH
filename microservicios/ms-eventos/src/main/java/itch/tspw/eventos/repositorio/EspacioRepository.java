package itch.tspw.eventos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.eventos.modelo.Espacio;

public interface EspacioRepository extends JpaRepository<Espacio, Integer> {
}
