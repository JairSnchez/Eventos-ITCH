package itch.tspw.service.jpa;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Agenda;
import itch.tspw.model.Categoria;
import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.model.EstadoEspacio;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.AgendaRepository;
import itch.tspw.repository.CategoriaRepository;
import itch.tspw.repository.EspacioRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.DatosInvalidos;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.IGestionEventoService;
import itch.tspw.service.IHorarioService;
import itch.tspw.service.IInscripcionService;

@Service
public class GestionEventoServiceJPA implements IGestionEventoService {

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private EspacioRepository espacioRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private AgendaRepository agendaRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private IAgendaService agendaService;

	@Autowired
	private IHorarioService horarioService;

	@Autowired
	private IInscripcionService inscripcionService;

	@Override
	@Transactional
	public Evento guardar(DatosEvento d) {
		Evento evento = d.id() == null ? new Evento()
				: eventoRepository.findById(d.id()).orElseThrow(() -> new DatosInvalidos("El evento no existe"));
		boolean nuevo = evento.getId() == null;

		Categoria categoria = d.idCategoria() == null ? null : categoriaRepository.findById(d.idCategoria()).orElse(null);
		Espacio espacio = d.idEspacio() == null ? null : espacioRepository.findById(d.idEspacio()).orElse(null);
		Usuario organizador = d.idOrganizador() == null ? null
				: usuarioRepository.findById(d.idOrganizador()).orElse(null);
		// Todo evento nace PROGRAMADO
		EstadoEvento estado = nuevo ? EstadoEvento.PROGRAMADO
				: (d.estado() != null ? d.estado() : evento.getEstado());
		EstadoEvento estadoAnterior = evento.getEstado();
		Integer idEspacioAnterior = evento.getEspacio() != null ? evento.getEspacio().getId() : null;
		Integer cupoAnterior = evento.getCupoMaximo();
		boolean mismoEspacio = espacio != null && Objects.equals(espacio.getId(), idEspacioAnterior);
		boolean cancelando = estado == EstadoEvento.CANCELADO;
		Agenda horario = nuevo ? null : horarioService.vigente(evento.getId()).orElse(null);

		List<String> errores = new ArrayList<>();
		if (d.titulo() == null || d.titulo().isBlank()) {
			errores.add("El titulo es obligatorio");
		} else if (d.titulo().length() > 150) {
			errores.add("El titulo no puede pasar de 150 caracteres");
		}
		if (d.descripcion() != null && d.descripcion().length() > 500) {
			errores.add("La descripcion no puede pasar de 500 caracteres");
		}
		if (categoria == null) {
			errores.add("La categoria es obligatoria");
		} else if (!Objects.equals(categoria.getEstado(), 1)
				&& (evento.getCategoria() == null || !evento.getCategoria().getId().equals(categoria.getId()))) {
			errores.add("La categoria elegida fue eliminada");
		}
		if (espacio == null) {
			errores.add("El espacio es obligatorio");
		} else if (!mismoEspacio
				&& (!Objects.equals(espacio.getActivo(), 1) || espacio.getEstado() != EstadoEspacio.DISPONIBLE)) {
			errores.add("El espacio elegido esta inactivo o en mantenimiento");
		}
		boolean mismoOrganizador = organizador != null && evento.getOrganizadorUsuario() != null
				&& organizador.getId().equals(evento.getOrganizadorUsuario().getId());
		if (organizador == null || (!mismoOrganizador && organizador.getRol() != RolUsuario.ORGANIZADOR)) {
			errores.add("El organizador es obligatorio y debe tener el rol ORGANIZADOR");
		}
		if (d.cupoMaximo() == null || d.cupoMaximo() < 1) {
			errores.add("El cupo es obligatorio y debe ser mayor a 0");
		} else {
			if (espacio != null && espacio.getCapacidad() != null && d.cupoMaximo() > espacio.getCapacidad()) {
				errores.add("El cupo (" + d.cupoMaximo() + ") supera la capacidad del espacio (" + espacio.getCapacidad() + ")");
			}
			if (!nuevo && !cancelando && d.cupoMaximo() < inscripcionService.contarInscritos(evento.getId())) {
				errores.add("El cupo no puede ser menor que los " + inscripcionService.contarInscritos(evento.getId())
						+ " ya inscritos");
			}
		}
		if (d.porcentajeAsistencia() == null || d.porcentajeAsistencia() < 1 || d.porcentajeAsistencia() > 100) {
			errores.add("El porcentaje de asistencia minima debe estar entre 1 y 100");
		}
		// De FINALIZADO dependen las constancias
		if (estado == EstadoEvento.FINALIZADO && estadoAnterior != EstadoEvento.FINALIZADO && !evento.yaTermino()) {
			errores.add("El evento solo puede quedar FINALIZADO despues de su ultimo dia y hora de fin");
		}
		if (errores.isEmpty() && !mismoEspacio && !cancelando && horario != null
				&& horario.getEstadoDisponibilidad() == EstadoDisponibilidad.OCUPADO) {
			List<Agenda> choques = agendaService.buscarTraslapes(espacio.getId(), horario.getFecha(), horario.getHoraInicio(),
					horario.getFechaFinEfectiva(), horario.getHoraFin(), horario.getPermitirFinDeSemana(), horario.getId());
			if (!choques.isEmpty()) {
				errores.add(HorarioServiceJPA.mensajeChoque(choques.get(0)));
			}
		}
		if (!errores.isEmpty()) {
			throw new DatosInvalidos(errores);
		}

		evento.setTitulo(d.titulo().trim());
		evento.setDescripcion(d.descripcion() == null ? null : d.descripcion().trim());
		evento.setCategoria(categoria);
		evento.setEspacio(espacio);
		evento.setOrganizadorUsuario(organizador);
		evento.setCupoMaximo(d.cupoMaximo());
		evento.setPorcentajeAsistencia(d.porcentajeAsistencia());
		evento.setEsAlAireLibre(Boolean.TRUE.equals(espacio.getEsAlAireLibre()));
		evento.setEstado(estado);
		eventoRepository.save(evento);
		if (nuevo) {
			return evento;
		}

		if (!mismoEspacio && horario != null) {
			horario.setEspacio(espacio);
			agendaRepository.save(horario);
		}

		String titulo = "\"" + evento.getTitulo() + "\"";
		if (cancelando) {
			if (estadoAnterior != EstadoEvento.CANCELADO) {
				// Libera el espacio y cancela los registros
				agendaRepository.findByEvento_Id(evento.getId()).stream()
						.filter(a -> a.getEstadoDisponibilidad() == EstadoDisponibilidad.OCUPADO)
						.forEach(a -> a.setEstadoDisponibilidad(EstadoDisponibilidad.DISPONIBLE));
				inscripcionService.cancelarPorEvento(evento.getId());
			}
			return evento;
		}
		if (estado != estadoAnterior && estado == EstadoEvento.REPROGRAMADO) {
			inscripcionService.avisar(evento.getId(), EstadoInscripcion.ACTIVAS, "Evento reprogramado",
					"El evento " + titulo + " fue reprogramado. Revisa su horario.");
		}
		if ((estado != estadoAnterior && estado == EstadoEvento.CAMBIO_UBICACION) || !mismoEspacio) {
			inscripcionService.avisar(evento.getId(), EstadoInscripcion.ACTIVAS, "Cambio de lugar",
					"El evento " + titulo + " sera en " + espacio.getNombre() + ".");
		}
		if (cupoAnterior != null && d.cupoMaximo() > cupoAnterior) {
			inscripcionService.promoverEspera(evento.getId());
		}
		return evento;
	}

	@Override
	@Transactional
	public void eliminar(Evento evento) {
		if (!agendaRepository.findByEvento_Id(evento.getId()).isEmpty()
				|| !inscripcionRepository.findByEventoIdOrderByFechaInscripcionAsc(evento.getId()).isEmpty()) {
			throw new DatosInvalidos("No se puede eliminar un evento con horario o inscripciones: mejor cancelalo");
		}
		eventoRepository.delete(evento);
		eventoRepository.flush();
	}
}
