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

// Solicitud que hace un invitado para inscribirse a un evento. La aprueba el organizador del evento o el administrador.
@Entity
@Table(name = "solicitud_inscripcion")
public class SolicitudInscripcion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idUsuario", nullable = false)
	private Usuario usuario;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEvento", nullable = false)
	private Evento evento;

	@Column(nullable = false)
	private LocalDateTime fechaSolicitud;

	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private EstadoSolicitud estado = EstadoSolicitud.PENDIENTE;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idResueltaPor")
	private Usuario resueltaPor;

	@Column
	private LocalDateTime fechaResolucion;

	public SolicitudInscripcion() {
	}

	public Integer getId() { return id; }
	public void setId(Integer id) { this.id = id; }
	public Usuario getUsuario() { return usuario; }
	public void setUsuario(Usuario usuario) { this.usuario = usuario; }
	public Evento getEvento() { return evento; }
	public void setEvento(Evento evento) { this.evento = evento; }
	public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
	public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
	public EstadoSolicitud getEstado() { return estado; }
	public void setEstado(EstadoSolicitud estado) { this.estado = estado; }
	public Usuario getResueltaPor() { return resueltaPor; }
	public void setResueltaPor(Usuario resueltaPor) { this.resueltaPor = resueltaPor; }
	public LocalDateTime getFechaResolucion() { return fechaResolucion; }
	public void setFechaResolucion(LocalDateTime fechaResolucion) { this.fechaResolucion = fechaResolucion; }
}
