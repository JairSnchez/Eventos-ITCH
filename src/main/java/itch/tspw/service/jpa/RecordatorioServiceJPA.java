package itch.tspw.service.jpa;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.INotificacionService;

// Recordatorio automatico: a cada inscrito le llega un aviso cuando faltan 24 horas o menos para el inicio del evento.
// Se revisa cada 10 minutos; cada inscripcion recibe el aviso una sola vez (recordatorioEnviado).
@Service
public class RecordatorioServiceJPA {

	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy 'a las' HH:mm",
			new Locale("es", "MX"));

	@Autowired
	private InscripcionRepository repoInscripcion;

	@Autowired
	private INotificacionService notificacionService;

	@Scheduled(fixedDelay = 600_000, initialDelay = 30_000)
	@Transactional
	public void enviarRecordatorios() {
		LocalDateTime ahora = LocalDateTime.now();
		for (Inscripcion ins : repoInscripcion.findByEstadoAndRecordatorioEnviadoFalse(EstadoInscripcion.INSCRITO)) {
			Evento ev = ins.getEvento();
			if (ev.getFechaInicio() == null || ev.getEstado() == EstadoEvento.CANCELADO
					|| ev.getEstado() == EstadoEvento.FINALIZADO) {
				continue;
			}
			LocalDateTime inicio = ev.getFechaInicio().atTime(ev.getHoraInicio() != null ? ev.getHoraInicio()
					: java.time.LocalTime.MIDNIGHT);
			if (!ahora.isBefore(inicio)) {
				// El evento ya empezo: no tiene sentido avisar, pero se marca para no volver a revisarlo
				ins.setRecordatorioEnviado(true);
				repoInscripcion.save(ins);
				continue;
			}
			if (ahora.isBefore(inicio.minusHours(24))) {
				continue; // todavia falta mas de un dia
			}
			if (ins.getEstudiante().getUsuario() != null) {
				notificacionService.enviar(ins.getEstudiante().getUsuario().getId(),
						inicio.toLocalDate().equals(ahora.toLocalDate()) ? "Recordatorio: tu evento es hoy"
								: "Recordatorio: tu evento es manana",
						"El evento \"" + ev.getTitulo() + "\" empieza " + inicio.format(FORMATO) + ".",
						TipoNotificacion.SISTEMA);
			}
			ins.setRecordatorioEnviado(true);
			repoInscripcion.save(ins);
		}
	}
}
