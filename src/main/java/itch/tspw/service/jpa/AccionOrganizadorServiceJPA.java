package itch.tspw.service.jpa;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.AccionOrganizador;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.repository.AgendaRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.service.IAccionOrganizadorService;
import itch.tspw.service.IInscripcionService;

@Service
public class AccionOrganizadorServiceJPA implements IAccionOrganizadorService {

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private AgendaRepository agendaRepository;

	@Autowired
	private IInscripcionService inscripcionService;

	@Override
	@Transactional
	public int ejecutar(Integer idEvento, AccionOrganizador accion) {
		Evento evento = eventoRepository.findById(idEvento)
				.orElseThrow(() -> new IllegalArgumentException("No existe el evento"));
		if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
			throw new IllegalStateException("El evento ya esta " + evento.getEstado());
		}
		if (accion == AccionOrganizador.MANTENER) {
			evento.setEstado(EstadoEvento.MANTENIDO);
			eventoRepository.save(evento);
			return 0;
		}
		if (accion != AccionOrganizador.CANCELAR) {
			throw new IllegalArgumentException("Para cambiar el lugar o la fecha usa la agenda del evento");
		}
		int avisados = (int) inscripcionService.buscarPorEvento(idEvento).stream()
				.filter(i -> EstadoInscripcion.ACTIVAS.contains(i.getEstado()))
				.count();
		evento.setEstado(EstadoEvento.CANCELADO);
		eventoRepository.save(evento);
		// Igual que al cancelar desde el evento: libera el espacio y cancela los registros
		agendaRepository.findByEvento_Id(idEvento).stream()
				.filter(a -> a.getEstadoDisponibilidad() == EstadoDisponibilidad.OCUPADO)
				.forEach(a -> a.setEstadoDisponibilidad(EstadoDisponibilidad.DISPONIBLE));
		inscripcionService.cancelarPorEvento(idEvento);
		return avisados;
	}
}
