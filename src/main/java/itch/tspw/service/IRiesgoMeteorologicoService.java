package itch.tspw.service;

import java.util.List;

import itch.tspw.model.PronosticoDiaEvento;

// Riesgo meteorologico de los eventos al aire libre: pronostico por dia del evento y aviso al organizador.
public interface IRiesgoMeteorologicoService {

	// Consulta el pronostico de cada dia del evento y lo guarda.
	// Regresa null si todo salio bien, o el texto del error.
	String revisarEvento(Integer idEvento);

	// Revision automatica de los eventos al aire libre proximos (una vez al dia por evento)
	void revisarEventosProximos();

	List<PronosticoDiaEvento> buscarPorEvento(Integer idEvento);

	boolean tieneRiesgo(Integer idEvento);
}
