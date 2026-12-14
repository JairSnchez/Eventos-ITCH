package itch.tspw.service.jpa;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Notificacion;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.model.Usuario;
import itch.tspw.repository.NotificacionRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.INotificacionService;

@Service
public class NotificacionServiceJPA implements INotificacionService {

	private static final Logger log = LoggerFactory.getLogger(NotificacionServiceJPA.class);

	@Autowired
	private NotificacionRepository repoNotificacion;

	@Autowired
	private UsuarioRepository repoUsuario;

	@Override
	@Transactional
	public Notificacion enviar(Integer idUsuario, String titulo, String mensaje, TipoNotificacion tipo) {
		Usuario usuario = repoUsuario.findById(idUsuario)
				.orElseThrow(() -> new IllegalArgumentException("El usuario no existe"));

		Notificacion n = new Notificacion();
		n.setUsuario(usuario);
		n.setTitulo(titulo);
		n.setMensaje(mensaje);
		n.setTipo(tipo);
		n.setFechaEnvio(LocalDateTime.now());
		n.setLeido(false);
		n = repoNotificacion.save(n);

		// TODO: conectar un servidor SMTP (spring-boot-starter-mail) para el envio real de correos.
		// Mientras tanto, las EMAIL solo quedan registradas y se avisa en el log.
		if (tipo == TipoNotificacion.EMAIL) {
			log.info("[EMAIL simulado] Para usuario {} | {} | {}", usuario.getCorreo(), titulo, mensaje);
		}
		return n;
	}

	@Override
	public List<Notificacion> buscarPorUsuario(Integer idUsuario) {
		return repoNotificacion.findByUsuarioIdOrderByFechaEnvioDesc(idUsuario);
	}

	@Override
	public long contarNoLeidas(Integer idUsuario) {
		return repoNotificacion.countByUsuarioIdAndLeidoFalse(idUsuario);
	}

	@Override
	@Transactional
	public Notificacion marcarLeida(Integer id) {
		Notificacion n = repoNotificacion.findById(id)
				.orElseThrow(() -> new IllegalArgumentException("La notificacion no existe"));
		n.setLeido(true);
		return repoNotificacion.save(n);
	}
}
