package itch.tspw.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Codigo del QR del evento para el dia: cambia cada dia y se calcula, no se guarda.
// Lo proyecta el organizador; cada participante lo escanea con su celular para registrar su entrada.
@Component
public class CodigoEventoDia {

	private final String secreto;

	// Sin clave configurada (app.qr.secreto) se usa una al azar: al reiniciar hay que volver a proyectar el QR
	public CodigoEventoDia(@Value("${app.qr.secreto:}") String configurado) {
		this.secreto = configurado.isBlank() ? UUID.randomUUID().toString() : configurado;
	}

	public String codigo(Integer idEvento, LocalDate fecha) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			byte[] hash = md.digest((idEvento + "|" + fecha + "|" + secreto).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 no disponible", e);
		}
	}

	public boolean valido(Integer idEvento, LocalDate fecha, String codigo) {
		return codigo != null && codigo.equals(codigo(idEvento, fecha));
	}
}
