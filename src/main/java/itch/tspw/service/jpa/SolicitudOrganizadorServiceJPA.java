package itch.tspw.service.jpa;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.EstadoSolicitud;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.SolicitudOrganizador;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.model.Usuario;
import itch.tspw.repository.SolicitudOrganizadorRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.INotificacionService;
import itch.tspw.service.ISolicitudOrganizadorService;

@Service
public class SolicitudOrganizadorServiceJPA implements ISolicitudOrganizadorService {

	private static final int MAX_MOTIVO = 500;

	@Autowired
	private SolicitudOrganizadorRepository repoSolicitud;

	@Autowired
	private UsuarioRepository repoUsuario;

	@Autowired
	private INotificacionService notificacionService;

	@Override
	@Transactional
	public SolicitudOrganizador solicitar(Integer idUsuario, String motivo) {
		Usuario usuario = repoUsuario.findById(idUsuario)
				.orElseThrow(() -> new IllegalStateException("La cuenta no existe"));
		if (usuario.getRol() != RolUsuario.ESTUDIANTE && usuario.getRol() != RolUsuario.DOCENTE) {
			throw new IllegalStateException("Solo los estudiantes y docentes pueden pedir ser organizadores");
		}
		if (motivo == null || motivo.isBlank()) {
			throw new IllegalStateException("Escribe el motivo de tu solicitud");
		}
		if (motivo.trim().length() > MAX_MOTIVO) {
			throw new IllegalStateException("El motivo no puede pasar de " + MAX_MOTIVO + " caracteres");
		}
		if (repoSolicitud.existsByUsuarioIdAndEstado(idUsuario, EstadoSolicitud.PENDIENTE)) {
			throw new IllegalStateException("Ya tienes una solicitud pendiente");
		}

		SolicitudOrganizador s = new SolicitudOrganizador();
		s.setUsuario(usuario);
		s.setMotivo(motivo.trim());
		s.setFechaSolicitud(LocalDateTime.now());
		s.setEstado(EstadoSolicitud.PENDIENTE);
		s = repoSolicitud.save(s);

		// Aviso a todos los administradores
		for (Usuario admin : repoUsuario.findByRol(RolUsuario.ADMINISTRADOR)) {
			notificacionService.enviar(admin.getId(), "Solicitud para ser organizador",
					usuario.getNombreCompleto() + " pide ser organizador.", TipoNotificacion.SISTEMA);
		}
		return s;
	}

	@Override
	public List<SolicitudOrganizador> buscarTodas() {
		return repoSolicitud.findAllByOrderByFechaSolicitudDesc();
	}

	@Override
	public List<SolicitudOrganizador> buscarDeUsuario(Integer idUsuario) {
		return repoSolicitud.findByUsuarioIdOrderByFechaSolicitudDesc(idUsuario);
	}

	@Override
	public SolicitudOrganizador buscarPorId(Integer id) {
		return repoSolicitud.findById(id).orElse(null);
	}

	@Override
	@Transactional
	public void aceptar(Integer idSolicitud) {
		SolicitudOrganizador s = pendiente(idSolicitud);
		s.setEstado(EstadoSolicitud.APROBADA);
		s.setFechaRespuesta(LocalDateTime.now());
		Usuario usuario = s.getUsuario();
		usuario.setRol(RolUsuario.ORGANIZADOR);
		repoUsuario.save(usuario);
		repoSolicitud.save(s);
		notificacionService.enviar(usuario.getId(), "Ya eres organizador",
				"El administrador acepto tu solicitud. Cierra sesion y vuelve a entrar para ver las opciones de organizador.",
				TipoNotificacion.SISTEMA);
	}

	@Override
	@Transactional
	public void rechazar(Integer idSolicitud) {
		SolicitudOrganizador s = pendiente(idSolicitud);
		s.setEstado(EstadoSolicitud.RECHAZADA);
		s.setFechaRespuesta(LocalDateTime.now());
		repoSolicitud.save(s);
		notificacionService.enviar(s.getUsuario().getId(), "Solicitud para ser organizador rechazada",
				"Tu solicitud para ser organizador no fue aprobada.", TipoNotificacion.SISTEMA);
	}

	private SolicitudOrganizador pendiente(Integer id) {
		SolicitudOrganizador s = repoSolicitud.findById(id)
				.orElseThrow(() -> new IllegalStateException("La solicitud no existe"));
		if (s.getEstado() != EstadoSolicitud.PENDIENTE) {
			throw new IllegalStateException("La solicitud ya fue resuelta");
		}
		return s;
	}
}
