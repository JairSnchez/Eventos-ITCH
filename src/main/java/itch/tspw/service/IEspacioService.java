package itch.tspw.service;

import java.util.List;

import itch.tspw.model.Espacio;

public interface IEspacioService {

	List<Espacio> buscarTodosEspacios();

	Espacio buscarPorId(Integer id);

	List<Espacio> buscarPorNombre(String nombre);

	void guardarEspacio(Espacio espacio);

	void eliminarEspacio(Integer id);
	// Solo los espacios con activo = 1. Se usa para no dejar elegir un
    // espacio inactivo al crear o editar un Evento.
	List<Espacio> buscarEspaciosActivos();

	// Espacios con activo = 1 y estado DISPONIBLE (no en MANTENIMIENTO): los unicos que se pueden
	// usar para un Evento o para reservar en Agenda.
	List<Espacio> buscarEspaciosReservables();
}
