package itch.tspw.service;

import java.util.List;

import itch.tspw.model.RegistroClima;

public interface IClimaService {

	// Consulta el clima actual en Open-Meteo, determina el nivel de riesgo y guarda el resultado.
	// idEvento es opcional (null si la consulta no es para un evento).
	RegistroClima consultarYGuardar(double latitud, double longitud, String ciudad, Integer idEvento);

	List<RegistroClima> historial();

	// Busca ciudades por nombre (Open-Meteo geocodificacion)
	List<itch.tspw.service.openmeteo.OpenMeteoClient.Lugar> buscarLugares(String texto);
}
