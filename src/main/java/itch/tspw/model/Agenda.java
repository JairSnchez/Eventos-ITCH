package itch.tspw.model;

import java.time.LocalDate;
import java.time.LocalTime;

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

@Entity
@Table(name = "agenda")
public class Agenda {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEvento", nullable = false)
	private Evento evento;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEspacio", nullable = false)
	private Espacio espacio;

	// Fecha de inicio del registro
	@Column(nullable = false)
	private LocalDate fecha;

	// Fecha de fin del registro. Puede ser igual a fecha (un solo dia). Es nullable solo por compatibilidad
	// con registros creados antes de existir este campo: en ese caso se toma fecha como fin (ver getFechaFinEfectiva).
	@Column
	private LocalDate fechaFin;

	@Column(nullable = false)
	private LocalTime horaInicio;

	@Column(nullable = false)
	private LocalTime horaFin;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private EstadoDisponibilidad estadoDisponibilidad = EstadoDisponibilidad.OCUPADO;

	public Agenda() {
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

	public Espacio getEspacio() {
		return espacio;
	}

	public void setEspacio(Espacio espacio) {
		this.espacio = espacio;
	}

	public LocalDate getFecha() {
		return fecha;
	}

	public void setFecha(LocalDate fecha) {
		this.fecha = fecha;
	}

	public LocalDate getFechaFin() {
		return fechaFin;
	}

	public void setFechaFin(LocalDate fechaFin) {
		this.fechaFin = fechaFin;
	}

	// Fecha de fin real: si el registro es anterior al campo fechaFin, cuenta como de un solo dia
	public LocalDate getFechaFinEfectiva() {
		return fechaFin != null ? fechaFin : fecha;
	}

	public LocalTime getHoraInicio() {
		return horaInicio;
	}

	public void setHoraInicio(LocalTime horaInicio) {
		this.horaInicio = horaInicio;
	}

	public LocalTime getHoraFin() {
		return horaFin;
	}

	public void setHoraFin(LocalTime horaFin) {
		this.horaFin = horaFin;
	}

	public EstadoDisponibilidad getEstadoDisponibilidad() {
		return estadoDisponibilidad;
	}

	public void setEstadoDisponibilidad(EstadoDisponibilidad estadoDisponibilidad) {
		this.estadoDisponibilidad = estadoDisponibilidad;
	}

	@Override
	public String toString() {
		return "Agenda [id=" + id + ", evento=" + evento + ", espacio=" + espacio + ", fecha=" + fecha
				+ ", fechaFin=" + fechaFin + ", horaInicio=" + horaInicio + ", horaFin=" + horaFin + ", estadoDisponibilidad="
				+ estadoDisponibilidad + "]";
	}

	// Solo el administrador puede autorizar que el horario cuente sabados y domingos
	@Column
	private Boolean permitirFinDeSemana = false;

	public boolean getPermitirFinDeSemana() {
		return Boolean.TRUE.equals(permitirFinDeSemana);
	}

	public void setPermitirFinDeSemana(boolean permitirFinDeSemana) {
		this.permitirFinDeSemana = permitirFinDeSemana;
	}
}
