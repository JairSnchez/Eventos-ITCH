package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import itch.tspw.model.EstadoEvento;

import itch.tspw.model.Evento;

public interface EventoRepository extends JpaRepository<Evento, Integer> {

	// Eventos que todavia se pueden agendar (se excluyen los de los estados indicados)
	List<Evento> findByEstadoNotIn(java.util.Collection<EstadoEvento> estados);

	List<Evento> findByTituloContainingIgnoreCase(String titulo);

	// Ahora que Evento tiene su propio espacio, la busqueda por lugar es directa
	List<Evento> findByEspacio_NombreContainingIgnoreCase(String lugar);

	// Lugar = espacio principal del evento O cualquier espacio donde tenga una agenda
	@Query("SELECT DISTINCT e FROM Evento e LEFT JOIN e.espacio es "
			+ "WHERE LOWER(es.nombre) LIKE LOWER(CONCAT('%', :lugar, '%')) "
			+ "OR e.id IN (SELECT a.evento.id FROM Agenda a WHERE LOWER(a.espacio.nombre) LIKE LOWER(CONCAT('%', :lugar, '%')))")
	List<Evento> buscarPorLugarOAgenda(@Param("lugar") String lugar);

	long countByCategoriaId(Integer idCategoria);

	List<Evento> findByEspacioId(Integer idEspacio);
}
