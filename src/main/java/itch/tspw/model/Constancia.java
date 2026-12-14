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

// Punto 10: constancia en PDF generada para los asistentes de un evento.
@Entity
@Table(name = "constancia")
public class Constancia {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEstudiante", nullable = false)
	private Estudiante estudiante;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEvento", nullable = false)
	private Evento evento;

	@Column(nullable = false, unique = true, length = 60)
	private String folioUnico;

	@Column(nullable = false)
	private LocalDateTime fechaEmision;

	@Column(nullable = false, length = 255)
	private String urlDocumentoPDF;

	@Column(nullable = false, length = 60)
	private String plantillaUsada;

	public Constancia() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Estudiante getEstudiante() {
		return estudiante;
	}

	public void setEstudiante(Estudiante estudiante) {
		this.estudiante = estudiante;
	}

	public Evento getEvento() {
		return evento;
	}

	public void setEvento(Evento evento) {
		this.evento = evento;
	}

	public String getFolioUnico() {
		return folioUnico;
	}

	public void setFolioUnico(String folioUnico) {
		this.folioUnico = folioUnico;
	}

	public LocalDateTime getFechaEmision() {
		return fechaEmision;
	}

	public void setFechaEmision(LocalDateTime fechaEmision) {
		this.fechaEmision = fechaEmision;
	}

	public String getUrlDocumentoPDF() {
		return urlDocumentoPDF;
	}

	public void setUrlDocumentoPDF(String urlDocumentoPDF) {
		this.urlDocumentoPDF = urlDocumentoPDF;
	}

	public String getPlantillaUsada() {
		return plantillaUsada;
	}

	public void setPlantillaUsada(String plantillaUsada) {
		this.plantillaUsada = plantillaUsada;
	}
}
