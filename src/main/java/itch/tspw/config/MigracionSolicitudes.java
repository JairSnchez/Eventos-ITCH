package itch.tspw.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.EstadoSolicitud;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.SolicitudInscripcion;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.repository.SolicitudRepository;

// Las solicitudes de inscripcion ahora son inscripciones en estado SOLICITADA. Las que estaban pendientes
// en la tabla anterior se pasan una sola vez y quedan marcadas como MIGRADA (no se borra nada).
@Component
@Order(3)
public class MigracionSolicitudes implements ApplicationRunner {

	@Autowired
	private SolicitudRepository solicitudRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		for (SolicitudInscripcion s : solicitudRepository.findAll()) {
			if (s.getEstado() != EstadoSolicitud.PENDIENTE) {
				continue;
			}
			estudianteRepository.findByUsuarioId(s.getUsuario().getId()).ifPresent(estudiante -> {
				Inscripcion ins = inscripcionRepository
						.findFirstByEventoIdAndEstudianteIdOrderByIdDesc(s.getEvento().getId(), estudiante.getId())
						.orElse(null);
				if (ins == null || !EstadoInscripcion.ACTIVAS.contains(ins.getEstado())) {
					if (ins == null) {
						ins = new Inscripcion();
						ins.setEvento(s.getEvento());
						ins.setEstudiante(estudiante);
					}
					ins.setEstado(EstadoInscripcion.SOLICITADA);
					ins.setFechaInscripcion(s.getFechaSolicitud());
					inscripcionRepository.save(ins);
				}
				s.setEstado(EstadoSolicitud.MIGRADA);
				solicitudRepository.save(s);
			});
		}
	}
}
