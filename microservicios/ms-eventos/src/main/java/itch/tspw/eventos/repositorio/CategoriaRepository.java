package itch.tspw.eventos.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.eventos.modelo.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {
}
