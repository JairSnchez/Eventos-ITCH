package itch.tspw.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

// Punto 9: generacion, cifrado (hash) y verificacion de codigos QR de acceso.
// Se busca por el hash SHA-256 del codigo (codigoHash).
@Entity
@Table(name = "codigo_qr")
public class CodigoQR {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idInscripcion", nullable = false)
	private Inscripcion inscripcion;

	@Column(nullable = false, unique = true, length = 64)
	private String codigoHash;

	// Imagen PNG del QR en formato data URI (data:image/png;base64,...)
	@Column(nullable = false, columnDefinition = "MEDIUMTEXT")
	private String qrImagenBase64Url;

	@Column(nullable = false)
	private LocalDateTime fechaGeneracion;

	@Column(nullable = false)
	private LocalDateTime fechaExpiracion;

	@Column(nullable = false)
	private Boolean fueUsado = false;

	// Dia del evento para el que sirve este QR (un QR por dia). Nulo en QR anteriores a los QR por dia.
	@Column
	private java.time.LocalDate fechaDia;

	public java.time.LocalDate getFechaDia() {
		return fechaDia;
	}

	public void setFechaDia(java.time.LocalDate fechaDia) {
		this.fechaDia = fechaDia;
	}

	// Codigo que se muestra en texto y va dentro del QR. Nulo en QR generados antes de guardarlo.
	@Column(length = 64)
	private String codigo;

	public CodigoQR() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Inscripcion getInscripcion() {
		return inscripcion;
	}

	public void setInscripcion(Inscripcion inscripcion) {
		this.inscripcion = inscripcion;
	}

	public String getCodigoHash() {
		return codigoHash;
	}

	public void setCodigoHash(String codigoHash) {
		this.codigoHash = codigoHash;
	}

	public String getQrImagenBase64Url() {
		return qrImagenBase64Url;
	}

	public void setQrImagenBase64Url(String qrImagenBase64Url) {
		this.qrImagenBase64Url = qrImagenBase64Url;
	}

	public LocalDateTime getFechaGeneracion() {
		return fechaGeneracion;
	}

	public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
		this.fechaGeneracion = fechaGeneracion;
	}

	public LocalDateTime getFechaExpiracion() {
		return fechaExpiracion;
	}

	public void setFechaExpiracion(LocalDateTime fechaExpiracion) {
		this.fechaExpiracion = fechaExpiracion;
	}

	public Boolean getFueUsado() {
		return fueUsado;
	}

	public void setFueUsado(Boolean fueUsado) {
		this.fueUsado = fueUsado;
	}

	public String getCodigo() {
		return codigo;
	}

	public void setCodigo(String codigo) {
		this.codigo = codigo;
	}
}
