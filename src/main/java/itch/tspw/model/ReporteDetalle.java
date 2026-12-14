package itch.tspw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Un renglon del reporte: un evento, categoria, estado o tipo de usuario con sus cifras
@Entity
@Table(name = "reportedetalle")
public class ReporteDetalle {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne
	@JoinColumn(name = "idReporte", nullable = false)
	private Reporte reporte;

	@Column(nullable = false, length = 200)
	private String nombre;

	@Column(length = 300)
	private String descripcion;

	@Column(nullable = false)
	private Integer eventos = 0;

	@Column(nullable = false)
	private Integer inscritos = 0;

	@Column(nullable = false)
	private Integer personas = 0;

	@Column(nullable = false)
	private Integer asistencias = 0;

	@Column(nullable = false)
	private Integer constancias = 0;

	public ReporteDetalle() {
	}

	public ReporteDetalle(String nombre) {
		this.nombre = nombre;
	}

	public Integer getId() {
		return id;
	}

	public Reporte getReporte() {
		return reporte;
	}

	public void setReporte(Reporte reporte) {
		this.reporte = reporte;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public Integer getEventos() {
		return eventos;
	}

	public void setEventos(Integer eventos) {
		this.eventos = eventos;
	}

	public Integer getInscritos() {
		return inscritos;
	}

	public void setInscritos(Integer inscritos) {
		this.inscritos = inscritos;
	}

	public Integer getPersonas() {
		return personas;
	}

	public void setPersonas(Integer personas) {
		this.personas = personas;
	}

	public Integer getAsistencias() {
		return asistencias;
	}

	public void setAsistencias(Integer asistencias) {
		this.asistencias = asistencias;
	}

	public Integer getConstancias() {
		return constancias;
	}

	public void setConstancias(Integer constancias) {
		this.constancias = constancias;
	}
}
