package itch.tspw.service.jpa;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import itch.tspw.model.Agenda;
import itch.tspw.repository.AgendaRepository;
import itch.tspw.service.IAgendaService;
import itch.tspw.web.DiasEvento;

@Service
public class AgendaServiceJPA implements IAgendaService {

	@Autowired
	private AgendaRepository repoAgenda;

	@Override
	public List<Agenda> buscarTodasAgendas() {
		return repoAgenda.findAll();
	}

	@Override
	public Agenda buscarPorId(Integer id) {
		return repoAgenda.findById(id).orElse(null);
	}

	@Override
	public List<Agenda> buscarPorFecha(LocalDate fecha) {
		return repoAgenda.findByFecha(fecha);
	}

	@Override
	public List<Agenda> buscarPorRangoFecha(LocalDate fechaInicio, LocalDate fechaFin) {
		return repoAgenda.findByFechaBetween(fechaInicio, fechaFin);
	}

	@Override
	public List<Agenda> buscarPorRangoHora(LocalTime horaInicio, LocalTime horaFin) {
		return repoAgenda.findByHoraInicioBetween(horaInicio, horaFin);
	}

	@Override
	public List<Agenda> buscarPorNombreEventoOEspacio(String texto) {
		return repoAgenda.buscarPorNombreEventoOEspacio(texto);
	}

	@Override
	public List<Agenda> buscarPorEvento(Integer idEvento) {
		return repoAgenda.findByEvento_Id(idEvento);
	}

	@Override
	public List<Agenda> buscarVigentesPorEspacio(Integer idEspacio) {
		return repoAgenda.buscarVigentesPorEspacio(idEspacio, LocalDate.now());
	}

	@Override
	public List<Agenda> buscarFiltrado(String texto, String lugar, LocalDate fecha, LocalDate fechaInicio, LocalDate fechaFin,
									   LocalTime horaInicio, LocalTime horaFin, LocalTime aLas) {
		return repoAgenda.buscarFiltrado(texto, lugar, fecha, fechaInicio, fechaFin, horaInicio, horaFin, aLas);
	}

	@Override
	public List<Agenda> buscarTraslapes(Integer idEspacio, LocalDate fechaInicio, LocalTime horaInicio,
										 LocalDate fechaFin, LocalTime horaFin, boolean finDeSemana, Integer idExcluir) {
		// Chocan si comparten algun dia efectivo y ademas las horas de cada dia se enciman
		List<LocalDate> dias = DiasEvento.efectivos(fechaInicio, fechaFin, finDeSemana);
		return repoAgenda.buscarCandidatosTraslape(idEspacio, fechaInicio, fechaFin, idExcluir).stream()
				.filter(a -> horasSeEnciman(a, horaInicio, horaFin))
				.filter(a -> DiasEvento.efectivos(a.getFecha(), a.getFechaFinEfectiva(), a.getPermitirFinDeSemana()).stream()
						.anyMatch(dias::contains))
				.toList();
	}

	// Un registro antiguo que termina "antes" de su hora de inicio (rango continuo) ocupa todo el dia
	private static boolean horasSeEnciman(Agenda a, LocalTime inicio, LocalTime fin) {
		return !a.getHoraFin().isAfter(a.getHoraInicio())
				|| (a.getHoraInicio().isBefore(fin) && inicio.isBefore(a.getHoraFin()));
	}

	@Override
	public void guardarAgenda(Agenda agenda) {
		repoAgenda.save(agenda);
	}

	@Override
	public void eliminarAgenda(Integer id) {
		repoAgenda.deleteById(id);
	}
}
