package itch.tspw.service.jpa;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import itch.tspw.model.Evento;
import itch.tspw.repository.EventoRepository;
import itch.tspw.service.IEventoService;

@Service
public class EventoServiceJPA implements IEventoService {

	@Autowired
	private EventoRepository repoEvento;

	@Override
	public List<Evento> buscarTodosEventos() {
		return repoEvento.findAll();
	}

	@Override
	public Evento buscarPorId(Integer id) {
		return repoEvento.findById(id).orElse(null);
	}

	@Override
	public List<Evento> buscarPorTitulo(String titulo) {
		return repoEvento.findByTituloContainingIgnoreCase(titulo);
	}

	@Override
	public List<Evento> buscarPorLugar(String lugar) {
		return repoEvento.buscarPorLugarOAgenda(lugar);
	}

	@Override
	public List<Evento> buscarEventosAgendables() {
		return repoEvento.findByEstadoNotIn(java.util.List.of(
				itch.tspw.model.EstadoEvento.CANCELADO, itch.tspw.model.EstadoEvento.FINALIZADO));
	}

	@Override
	public void guardarEvento(Evento evento) {
		repoEvento.save(evento);
	}

	@Override
	public void eliminarEvento(Integer id) {
		repoEvento.deleteById(id);
	}
}
