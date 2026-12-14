package itch.tspw.service.jpa;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Constancia;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.repository.ConstanciaRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.service.IConstanciaService;
import itch.tspw.service.INotificacionService;
import itch.tspw.web.DiasEvento;

@Service
public class ConstanciaServiceJPA implements IConstanciaService {

	private static final String PLANTILLA = "PLANTILLA_PARTICIPACION_V2";

	// Carpeta en disco donde se guardan los PDF
	@Value("${app.constancias.dir:./data/constancias}")
	private String carpetaConstancias;

	@Autowired
	private ConstanciaRepository repoConstancia;

	@Autowired
	private InscripcionRepository repoInscripcion;

	@Autowired
	private EventoRepository repoEvento;

	@Autowired
	private IAsistenciaService asistenciaService;

	@Autowired
	private INotificacionService notificacionService;

	@Override
	@Transactional
	public Resultado generarDeEvento(Integer idEvento) {
		Evento evento = repoEvento.findById(idEvento)
				.orElseThrow(() -> new IllegalStateException("El evento no existe"));
		if (evento.getEstado() != EstadoEvento.FINALIZADO) {
			throw new IllegalStateException("Las constancias solo se generan cuando el evento esta FINALIZADO");
		}
		int nuevas = 0;
		int existentes = 0;
		int noCumplen = 0;
		for (Inscripcion ins : repoInscripcion.findByEventoIdOrderByFechaInscripcionAsc(idEvento)) {
			if (ins.getEstado() != EstadoInscripcion.INSCRITO) {
				continue;
			}
			if (repoConstancia.findByEventoIdAndEstudianteId(idEvento, ins.getEstudiante().getId()).isPresent()) {
				existentes++;
			} else if (!asistenciaService.cumpleConstancia(evento, ins.getId())) {
				noCumplen++;
			} else {
				crear(ins);
				nuevas++;
			}
		}
		return new Resultado(nuevas, existentes, noCumplen);
	}

	private void crear(Inscripcion ins) {
		Constancia c = new Constancia();
		c.setEstudiante(ins.getEstudiante());
		c.setEvento(ins.getEvento());
		c.setFechaEmision(LocalDateTime.now());
		c.setPlantillaUsada(PLANTILLA);
		// El folio lleva el id, que no existe hasta guardar
		c.setFolioUnico(UUID.randomUUID().toString());
		c.setUrlDocumentoPDF("pendiente");
		c = repoConstancia.saveAndFlush(c);
		String folio = String.format("ITCH-%d-%05d", c.getFechaEmision().getYear(), c.getId());
		c.setFolioUnico(folio);
		c.setUrlDocumentoPDF("/constancias/" + folio + ".pdf");
		c = repoConstancia.save(c);
		pdf(c);
		if (ins.getEstudiante().getUsuario() != null) {
			notificacionService.enviar(ins.getEstudiante().getUsuario().getId(), "Tu constancia esta lista",
					"Ya puedes descargar tu constancia del evento \"" + ins.getEvento().getTitulo() + "\". Folio: " + folio + ".",
					TipoNotificacion.SISTEMA);
		}
	}

	@Override
	public Path pdf(Constancia c) {
		// Solo el nombre del archivo guardado, nunca carpetas
		Path archivo = Paths.get(carpetaConstancias).toAbsolutePath()
				.resolve(Paths.get(c.getUrlDocumentoPDF()).getFileName());
		if (Files.exists(archivo)) {
			return archivo;
		}
		Evento evento = c.getEvento();
		int total = DiasEvento.dias(evento).size();
		int asistidos = repoInscripcion
				.findFirstByEventoIdAndEstudianteIdOrderByIdDesc(evento.getId(), c.getEstudiante().getId())
				.map(i -> asistenciaService.diasAsistidos(evento, i.getId()))
				.orElse(total);
		try {
			Files.createDirectories(archivo.getParent());
			PdfConstancia.escribir(archivo, c, asistidos, total);
		} catch (IOException e) {
			throw new IllegalStateException("No se pudo generar el PDF de la constancia", e);
		}
		return archivo;
	}

	@Override
	public List<Constancia> buscarPorEvento(Integer idEvento) {
		return repoConstancia.findByEventoId(idEvento);
	}
}
