package itch.tspw.service.jpa;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import itch.tspw.model.Asistencia;
import itch.tspw.model.CodigoQR;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.MetodoValidacion;
import itch.tspw.repository.AsistenciaRepository;
import itch.tspw.repository.CodigoQRRepository;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.service.ICodigoQRService;
import itch.tspw.web.DiasEvento;
import itch.tspw.web.ImagenQR;

@Service
public class CodigoQRServiceJPA implements ICodigoQRService {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final SecureRandom random = new SecureRandom();

	@Autowired
	private CodigoQRRepository repoCodigoQR;

	@Autowired
	private AsistenciaRepository repoAsistencia;

	@Autowired
	private IAsistenciaService asistenciaService;

	// Direccion base de la app: va dentro del QR
	@Value("${app.base-url:http://localhost:8080}")
	private String baseUrl;

	@Override
	@Transactional
	public List<CodigoQR> deInscripcion(Inscripcion ins) {
		List<CodigoQR> resultado = new ArrayList<>();
		Evento evento = ins.getEvento();
		if (ins.getEstado() != EstadoInscripcion.INSCRITO || !evento.tieneHorario()) {
			return resultado;
		}
		List<CodigoQR> guardados = repoCodigoQR.findByInscripcionId(ins.getId());
		for (LocalDate dia : DiasEvento.dias(evento)) {
			CodigoQR qr = guardados.stream().filter(q -> dia.equals(q.getFechaDia())).findFirst().orElse(null);
			if (qr == null) {
				qr = new CodigoQR();
				qr.setInscripcion(ins);
				qr.setFechaDia(dia);
				qr.setFechaGeneracion(LocalDateTime.now());
				qr.setFueUsado(repoAsistencia.findByInscripcionIdAndFecha(ins.getId(), dia).isPresent());
			}
			if (qr.getCodigo() == null) {
				asignarCodigo(qr);
			}
			// Vence a la hora de fin (aunque el horario haya cambiado despues de generarlo)
			qr.setFechaExpiracion(dia.atTime(evento.getHoraFin()));
			resultado.add(repoCodigoQR.save(qr));
		}
		return resultado;
	}

	@Override
	@Transactional(readOnly = true)
	public CodigoQR buscarPorCodigo(String codigo) {
		if (codigo == null || codigo.isBlank()) {
			throw new IllegalArgumentException("El codigo QR es obligatorio");
		}
		return repoCodigoQR.findByCodigoHash(sha256(codigo.trim()))
				.orElseThrow(() -> new IllegalArgumentException("Codigo QR no valido"));
	}

	@Override
	@Transactional
	public Asistencia validarYRegistrarAsistencia(String codigo) {
		CodigoQR qr = buscarPorCodigo(codigo);
		if (Boolean.TRUE.equals(qr.getFueUsado())) {
			throw new IllegalStateException("El codigo QR ya fue usado");
		}
		if (qr.getFechaDia() != null && !qr.getFechaDia().equals(LocalDate.now())) {
			throw new IllegalStateException("Este codigo QR es para el dia " + qr.getFechaDia().format(FECHA));
		}
		return asistenciaService.registrar(qr.getInscripcion().getId(), MetodoValidacion.QR);
	}

	@Override
	public String imagen(CodigoQR qr) {
		return ImagenQR.dataUri(url(qr.getCodigo()));
	}

	private String url(String codigo) {
		return baseUrl.replaceAll("/+$", "") + "/asistencia/validar/" + codigo;
	}

	// SHA-256 de (inscripcion + dia + valor aleatorio)
	private void asignarCodigo(CodigoQR qr) {
		byte[] azar = new byte[32];
		random.nextBytes(azar);
		String codigo = sha256(qr.getInscripcion().getId() + "|" + qr.getFechaDia() + "|"
				+ HexFormat.of().formatHex(azar));
		qr.setCodigo(codigo);
		qr.setCodigoHash(sha256(codigo));
		qr.setQrImagenBase64Url(ImagenQR.dataUri(url(codigo)));
	}

	private String sha256(String texto) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(md.digest(texto.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 no disponible", e);
		}
	}
}
