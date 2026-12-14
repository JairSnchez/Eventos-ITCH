package itch.tspw.service.jpa;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Agenda;
import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.model.EstadoEspacio;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.repository.AgendaRepository;
import itch.tspw.repository.EspacioRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.service.DatosInvalidos;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.IHorarioService;
import itch.tspw.service.IInscripcionService;
import itch.tspw.web.ReglasAgenda;

@Service
public class HorarioServiceJPA implements IHorarioService {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	@Autowired
	private AgendaRepository agendaRepository;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private EspacioRepository espacioRepository;

	@Autowired
	private IAgendaService agendaService;

	@Autowired
	private IInscripcionService inscripcionService;

	@Override
	@Transactional
	public String guardar(DatosHorario d) {
		Agenda anterior = d.id() == null ? null : agendaRepository.findById(d.id()).orElse(null);
		// El evento de un horario ya creado no cambia
		Integer idEvento = anterior != null ? anterior.getEvento().getId() : d.idEvento();
		Evento evento = idEvento == null ? null : eventoRepository.findById(idEvento).orElse(null);
		Espacio espacio = d.idEspacio() == null ? null : espacioRepository.findById(d.idEspacio()).orElse(null);
		EstadoDisponibilidad estado = anterior == null || d.estadoDisponibilidad() == null
				? EstadoDisponibilidad.OCUPADO : d.estadoDisponibilidad();
		boolean finDeSemana = Boolean.TRUE.equals(d.permitirFinDeSemana());

		List<String> errores = new ArrayList<>();
		if (evento == null) {
			errores.add("El evento es obligatorio");
		}
		if (espacio == null) {
			errores.add("El lugar es obligatorio");
		}
		if (d.fecha() == null || d.fechaFin() == null) {
			errores.add("Las fechas de inicio y de fin son obligatorias");
		}
		if (d.horaInicio() == null || d.horaFin() == null) {
			errores.add("Las horas de inicio y de fin son obligatorias");
		}
		if (!errores.isEmpty()) {
			throw new DatosInvalidos(errores);
		}

		if (anterior == null) {
			if (vigente(evento.getId()).isPresent()) {
				errores.add("Ese evento ya tiene un horario: editalo en la agenda");
			}
			if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
				errores.add("No se puede agendar un evento " + evento.getEstado());
			}
		}
		if (d.fechaFin().isBefore(d.fecha())) {
			errores.add("La fecha de fin no puede ser anterior a la fecha de inicio");
		}
		if (!d.horaFin().isAfter(d.horaInicio())) {
			errores.add("La hora de fin debe ser posterior a la hora de inicio");
		} else if (!ReglasAgenda.dentroDeHorario(d.horaInicio(), d.horaFin())) {
			errores.add("Las horas deben estar entre las 7:00 y las 21:00");
		}
		if (!finDeSemana && (ReglasAgenda.esFinDeSemana(d.fecha()) || ReglasAgenda.esFinDeSemana(d.fechaFin()))) {
			errores.add("No se puede iniciar ni terminar en sabado o domingo sin autorizacion del administrador");
		}
		if (d.fecha().isBefore(LocalDate.now()) && (anterior == null || !d.fecha().equals(anterior.getFecha()))) {
			errores.add("No se puede agendar en una fecha pasada");
		}

		boolean mismoEspacio = anterior != null && anterior.getEspacio().getId().equals(espacio.getId());
		if (!mismoEspacio && (!Objects.equals(espacio.getActivo(), 1) || espacio.getEstado() != EstadoEspacio.DISPONIBLE)) {
			errores.add("El lugar elegido esta inactivo o en mantenimiento");
		}
		if (espacio.getCapacidad() != null && evento.getCupoMaximo() != null
				&& evento.getCupoMaximo() > espacio.getCapacidad()) {
			errores.add("El cupo del evento (" + evento.getCupoMaximo() + ") supera la capacidad del lugar ("
					+ espacio.getCapacidad() + ")");
		}
		if (estado == EstadoDisponibilidad.OCUPADO) {
			if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
				errores.add("Un evento " + evento.getEstado() + " no puede ocupar un espacio");
			} else if (errores.isEmpty()) {
				List<Agenda> choques = agendaService.buscarTraslapes(espacio.getId(), d.fecha(), d.horaInicio(),
						d.fechaFin(), d.horaFin(), finDeSemana, d.id());
				if (!choques.isEmpty()) {
					errores.add(mensajeChoque(choques.get(0)));
				}
			}
		}
		if (!errores.isEmpty()) {
			throw new DatosInvalidos(errores);
		}

		// Se compara antes de sobrescribir el registro
		boolean cambioHorario = anterior != null && (!anterior.getFecha().equals(d.fecha())
				|| !anterior.getFechaFinEfectiva().equals(d.fechaFin()) || !anterior.getHoraInicio().equals(d.horaInicio())
				|| !anterior.getHoraFin().equals(d.horaFin()) || anterior.getPermitirFinDeSemana() != finDeSemana);
		boolean cambioLugar = anterior != null && !anterior.getEspacio().getId().equals(espacio.getId());

		Agenda a = anterior != null ? anterior : new Agenda();
		a.setEvento(evento);
		a.setEspacio(espacio);
		a.setFecha(d.fecha());
		a.setFechaFin(d.fechaFin());
		a.setHoraInicio(d.horaInicio());
		a.setHoraFin(d.horaFin());
		a.setPermitirFinDeSemana(finDeSemana);
		a.setEstadoDisponibilidad(estado);
		agendaRepository.save(a);

		// Cambiar el lugar en la agenda cambia el lugar del evento
		evento.setEspacio(espacio);
		evento.setEsAlAireLibre(Boolean.TRUE.equals(espacio.getEsAlAireLibre()));
		if (evento.getEstado() == EstadoEvento.EN_RIESGO && (cambioLugar || cambioHorario)) {
			evento.setEstado(cambioLugar ? EstadoEvento.CAMBIO_UBICACION : EstadoEvento.REPROGRAMADO);
		}
		sincronizar(evento);

		if (cambioLugar) {
			inscripcionService.avisar(evento.getId(), EstadoInscripcion.CONFIRMADAS, "Cambio de lugar",
					"El evento \"" + evento.getTitulo() + "\" ahora sera en " + espacio.getNombre() + ".");
		}
		if (cambioHorario) {
			inscripcionService.avisar(evento.getId(), EstadoInscripcion.CONFIRMADAS, "Cambio de horario",
					"El evento \"" + evento.getTitulo() + "\" ahora sera del " + d.fecha().format(FECHA) + " al "
							+ d.fechaFin().format(FECHA) + ", de " + d.horaInicio() + " a " + d.horaFin() + ".");
			inscripcionService.rearmarRecordatorios(evento.getId());
		}
		return "Horario guardado correctamente";
	}

	static String mensajeChoque(Agenda choque) {
		return "El espacio ya esta ocupado en ese horario: del " + choque.getFecha().format(FECHA) + " al "
				+ choque.getFechaFinEfectiva().format(FECHA) + ", de " + choque.getHoraInicio() + " a "
				+ choque.getHoraFin() + " (" + choque.getEvento().getTitulo() + ")";
	}

	@Override
	@Transactional
	public void eliminar(Agenda agenda) {
		Evento evento = agenda.getEvento();
		if (agenda.getEstadoDisponibilidad() != EstadoDisponibilidad.CANCELADO
				&& inscripcionService.tieneParticipantes(evento.getId())) {
			throw new DatosInvalidos("No se puede eliminar el horario: el evento tiene inscritos o lista de espera");
		}
		agendaRepository.delete(agenda);
		agendaRepository.flush();
		sincronizar(evento);
	}

	@Override
	public Optional<Agenda> vigente(Integer idEvento) {
		return agendaRepository.findFirstByEvento_IdAndEstadoDisponibilidadNotOrderByIdDesc(idEvento,
				EstadoDisponibilidad.CANCELADO);
	}

	@Override
	@Transactional
	public void sincronizar(Evento evento) {
		Agenda a = vigente(evento.getId()).orElse(null);
		evento.setFechaInicio(a == null ? null : a.getFecha());
		evento.setFechaFin(a == null ? null : a.getFechaFinEfectiva());
		evento.setHoraInicio(a == null ? null : a.getHoraInicio());
		evento.setHoraFin(a == null ? null : a.getHoraFin());
		evento.setFinDeSemana(a != null && a.getPermitirFinDeSemana());
		eventoRepository.save(evento);
	}
}
