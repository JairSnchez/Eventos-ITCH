package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

	List<Categoria> findByNombreContainingIgnoreCase(String nombre);
	List<Categoria> findByEstado(Integer estado);

	java.util.Optional<Categoria> findFirstByNombreIgnoreCase(String nombre);
}
