package itch.tspw.service;

import java.util.List;

import itch.tspw.model.Evento;

public interface IEventoService {

	List<Evento> buscarTodosEventos();

	Evento buscarPorId(Integer id);

	List<Evento> buscarPorTitulo(String titulo);

	List<Evento> buscarPorLugar(String lugar);

	// Eventos que no estan CANCELADO ni FINALIZADO: los unicos que tiene sentido agendar
	List<Evento> buscarEventosAgendables();

	void guardarEvento(Evento evento);

	void eliminarEvento(Integer id);
}
