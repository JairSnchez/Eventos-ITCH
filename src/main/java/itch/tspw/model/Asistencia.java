package itch.tspw.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Punto 8: registro y verificacion de la entrada de participantes a los eventos.
@Entity
@Table(name = "asistencia")
public class Asistencia {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	// Una asistencia por inscripcion y por dia del evento (ver fecha)
	@ManyToOne
	@JoinColumn(name = "idInscripcion", nullable = false)
	private Inscripcion inscripcion;

	// Dia del evento al que corresponde la entrada. Nulo solo en registros anteriores a los QR por dia.
	@Column
	private LocalDate fecha;

	@ManyToOne
	@JoinColumn(name = "idEvento", nullable = false)
	private Evento evento;

	@ManyToOne
	@JoinColumn(name = "idEstudiante", nullable = false)
	private Estudiante estudiante;

	@Column(nullable = false)
	private LocalDateTime fechaHoraEntrada;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private MetodoValidacion metodoValidacion;

	@Column(nullable = false)
	private Boolean asistio = true;

	public Asistencia() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public LocalDate getFecha() {
		return fecha;
	}

	public void setFecha(LocalDate fecha) {
		this.fecha = fecha;
	}

	public Inscripcion getInscripcion() {
		return inscripcion;
	}

	public void setInscripcion(Inscripcion inscripcion) {
		this.inscripcion = inscripcion;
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

	public LocalDateTime getFechaHoraEntrada() {
		return fechaHoraEntrada;
	}

	public void setFechaHoraEntrada(LocalDateTime fechaHoraEntrada) {
		this.fechaHoraEntrada = fechaHoraEntrada;
	}

	public MetodoValidacion getMetodoValidacion() {
		return metodoValidacion;
	}

	public void setMetodoValidacion(MetodoValidacion metodoValidacion) {
		this.metodoValidacion = metodoValidacion;
	}

	public Boolean getAsistio() {
		return asistio;
	}

	public void setAsistio(Boolean asistio) {
		this.asistio = asistio;
	}
}
