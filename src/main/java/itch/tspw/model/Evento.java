package itch.tspw.model;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.Column;
import itch.tspw.model.Usuario;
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
@Table(name = "evento")
public class Evento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, length = 150)
	private String titulo;

	@Column(length = 500)
	private String descripcion;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idCategoria")
	private Categoria categoria;

	// Lugar principal donde se realiza el evento. Agenda sigue existiendo para
	// controlar fecha/hora especificas (y puede reflejar cambios de lugar),
	// pero el espacio "titular" del evento vive aqui, como pide el requisito.
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idEspacio")
	private Espacio espacio;

	// Cuenta con rol ORGANIZADOR responsable del evento. Solo ese organizador (y el administrador) lo gestiona.
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idOrganizador")
	private Usuario organizadorUsuario;

	@Column
	private Integer cupoMaximo;

	@Column(nullable = false)
	private Boolean esAlAireLibre = false;

	@Enumerated(EnumType.STRING)
	@Column(length = 30, nullable = false)
	private EstadoEvento estado = EstadoEvento.PROGRAMADO;

	// Fechas y horas del evento. Al guardar el evento se crea (o actualiza) su registro en Agenda con estos datos.
	// Nullable por compatibilidad con eventos creados antes de existir estos campos.
	@Column
	private LocalDate fechaInicio;

	@Column
	private LocalDate fechaFin;

	@Column
	private LocalTime horaInicio;

	@Column
	private LocalTime horaFin;

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public Categoria getCategoria() {
		return categoria;
	}

	public void setCategoria(Categoria categoria) {
		this.categoria = categoria;
	}

	public Espacio getEspacio() {
		return espacio;
	}

	public void setEspacio(Espacio espacio) {
		this.espacio = espacio;
	}

	public Usuario getOrganizadorUsuario() {
		return organizadorUsuario;
	}

	public void setOrganizadorUsuario(Usuario organizadorUsuario) {
		this.organizadorUsuario = organizadorUsuario;
	}

	public Integer getCupoMaximo() {
		return cupoMaximo;
	}

	public void setCupoMaximo(Integer cupoMaximo) {
		this.cupoMaximo = cupoMaximo;
	}

	public Boolean getEsAlAireLibre() {
		return esAlAireLibre;
	}

	public void setEsAlAireLibre(Boolean esAlAireLibre) {
		this.esAlAireLibre = esAlAireLibre;
	}

	public EstadoEvento getEstado() {
		return estado;
	}

	public void setEstado(EstadoEvento estado) {
		this.estado = estado;
	}

	public LocalDate getFechaInicio() {
		return fechaInicio;
	}

	public void setFechaInicio(LocalDate fechaInicio) {
		this.fechaInicio = fechaInicio;
	}

	public LocalDate getFechaFin() {
		return fechaFin;
	}

	public void setFechaFin(LocalDate fechaFin) {
		this.fechaFin = fechaFin;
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

	@Override
	public String toString() {
		return "Evento [id=" + id + ", titulo=" + titulo + ", descripcion=" + descripcion + ", categoria=" + categoria
				+ ", espacio=" + espacio + ", organizador=" + (organizadorUsuario != null ? organizadorUsuario.getUsername() : null) + ", cupoMaximo=" + cupoMaximo
				+ ", esAlAireLibre=" + esAlAireLibre + ", estado=" + estado + "]";
	}

	// Porcentaje de dias a los que hay que asistir para obtener la constancia (1 a 100)
	@Column
	private Integer porcentajeAsistencia = 100;

	// Copia de la agenda (igual que las fechas): el horario incluye sabados y domingos
	@Column
	private Boolean finDeSemana = false;

	public Integer getPorcentajeAsistencia() {
		return porcentajeAsistencia != null ? porcentajeAsistencia : 100;
	}

	public void setPorcentajeAsistencia(Integer porcentajeAsistencia) {
		this.porcentajeAsistencia = porcentajeAsistencia;
	}

	public boolean getFinDeSemana() {
		return Boolean.TRUE.equals(finDeSemana);
	}

	public void setFinDeSemana(boolean finDeSemana) {
		this.finDeSemana = finDeSemana;
	}

	// Tiene fechas y horas, es decir, ya esta agendado
	public boolean tieneHorario() {
		return fechaInicio != null && fechaFin != null && horaInicio != null && horaFin != null;
	}

	public boolean yaEmpezo() {
		return tieneHorario() && !java.time.LocalDateTime.now().isBefore(fechaInicio.atTime(horaInicio));
	}

	public boolean yaTermino() {
		return tieneHorario() && !java.time.LocalDateTime.now().isBefore(fechaFin.atTime(horaFin));
	}
}
