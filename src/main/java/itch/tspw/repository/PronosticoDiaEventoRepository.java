package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.PronosticoDiaEvento;

public interface PronosticoDiaEventoRepository extends JpaRepository<PronosticoDiaEvento, Integer> {

	// Pronostico de los dias de un evento, en orden de fecha
	List<PronosticoDiaEvento> findByEventoIdOrderByFechaPronosticoAsc(Integer idEvento);

	// Cuantos dias del evento tienen riesgo
	long countByEventoIdAndRiesgoMeteorologico(Integer idEvento, Boolean riesgoMeteorologico);
}
