package itch.tspw.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Punto 7: registro de alumnos a eventos y control del cupo.
@Entity
@Table(name = "inscripcion")
public class Inscripcion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEvento", nullable = false)
	private Evento evento;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEstudiante", nullable = false)
	private Estudiante estudiante;

	@Column(nullable = false)
	private LocalDateTime fechaInscripcion;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private EstadoInscripcion estado = EstadoInscripcion.INSCRITO;

	// Ya se le envio el recordatorio de 24 horas antes del inicio del evento
	@Column(nullable = false)
	private Boolean recordatorioEnviado = false;

	public Boolean getRecordatorioEnviado() {
		return recordatorioEnviado;
	}

	public void setRecordatorioEnviado(Boolean recordatorioEnviado) {
		this.recordatorioEnviado = recordatorioEnviado;
	}

	public Inscripcion() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public Evento getEvento() {
		return evento;
	}

	public void setEvento(Evento evento) {
		this.evento = evento;
	}

	public Estudiante getEstudiante() {
		return estudiante;
	}

	public void setEstudiante(Estudiante estudiante) {
		this.estudiante = estudiante;
	}

	public LocalDateTime getFechaInscripcion() {
		return fechaInscripcion;
	}

	public void setFechaInscripcion(LocalDateTime fechaInscripcion) {
		this.fechaInscripcion = fechaInscripcion;
	}

	public EstadoInscripcion getEstado() {
		return estado;
	}

	public void setEstado(EstadoInscripcion estado) {
		this.estado = estado;
	}
}
