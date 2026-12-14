package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoEspacio;

public interface EspacioRepository extends JpaRepository<Espacio, Integer> {

	List<Espacio> findByNombreContainingIgnoreCase(String nombre);
	List<Espacio> findByActivo(Integer activo);

	java.util.Optional<Espacio> findFirstByNombreIgnoreCase(String nombre);
	List<Espacio> findByActivoAndEstado(Integer activo, EstadoEspacio estado);
}
