package itch.tspw.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

// Punto 13: reporte guardado con sus renglones (ReporteDetalle), su rango de fechas y sus filtros.
@Entity
@Table(name = "reporte")
public class Reporte {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private TipoReporte tipoReporte;

	@Column
	private LocalDate fechaDesde;

	@Column
	private LocalDate fechaHasta;

	@Column(length = 150)
	private String filtroEvento;

	@Column(length = 150)
	private String filtroCategoria;

	@Column(length = 150)
	private String filtroOrganizador;

	@Column(length = 400)
	private String parametrosFiltro;

	@Column(nullable = false)
	private LocalDateTime fechaGeneracion;

	// Personas distintas que asistieron en el periodo
	@Column
	private Integer personasDistintas = 0;

	// Quien genero el reporte (el administrador ve todos; el organizador solo los suyos)
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "idUsuario")
	private Usuario usuario;

	@OneToMany(mappedBy = "reporte", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("id ASC")
	private List<ReporteDetalle> detalles = new ArrayList<>();

	// Totales de los renglones (no se guardan: se calculan)
	public int getTotalEventos() {
		return detalles.stream().mapToInt(ReporteDetalle::getEventos).sum();
	}

	public int getTotalInscritos() {
		return detalles.stream().mapToInt(ReporteDetalle::getInscritos).sum();
	}

	public int getTotalPersonas() {
		return detalles.stream().mapToInt(ReporteDetalle::getPersonas).sum();
	}

	public int getTotalAsistencias() {
		return detalles.stream().mapToInt(ReporteDetalle::getAsistencias).sum();
	}

	public int getTotalConstancias() {
		return detalles.stream().mapToInt(ReporteDetalle::getConstancias).sum();
	}

	// Valor mas alto de la grafica (al menos 1, para dividir)
	public int getMaximoGrafica() {
		boolean porEstado = tipoReporte == TipoReporte.EVENTOS_POR_ESTADO;
		return Math.max(1, detalles.stream()
				.mapToInt(d -> porEstado ? d.getEventos() : Math.max(d.getPersonas(), d.getAsistencias()))
				.max().orElse(0));
	}

	public Reporte() {
	}

	public Integer getId() {
		return id;
	}

	public TipoReporte getTipoReporte() {
		return tipoReporte;
	}

	public void setTipoReporte(TipoReporte tipoReporte) {
		this.tipoReporte = tipoReporte;
	}

	public LocalDate getFechaDesde() {
		return fechaDesde;
	}

	public void setFechaDesde(LocalDate fechaDesde) {
		this.fechaDesde = fechaDesde;
	}

	public LocalDate getFechaHasta() {
		return fechaHasta;
	}

	public void setFechaHasta(LocalDate fechaHasta) {
		this.fechaHasta = fechaHasta;
	}

	public String getFiltroEvento() {
		return filtroEvento;
	}

	public void setFiltroEvento(String filtroEvento) {
		this.filtroEvento = filtroEvento;
	}

	public String getFiltroCategoria() {
		return filtroCategoria;
	}

	public void setFiltroCategoria(String filtroCategoria) {
		this.filtroCategoria = filtroCategoria;
	}

	public String getFiltroOrganizador() {
		return filtroOrganizador;
	}

	public void setFiltroOrganizador(String filtroOrganizador) {
		this.filtroOrganizador = filtroOrganizador;
	}

	public String getParametrosFiltro() {
		return parametrosFiltro;
	}

	public void setParametrosFiltro(String parametrosFiltro) {
		this.parametrosFiltro = parametrosFiltro;
	}

	public LocalDateTime getFechaGeneracion() {
		return fechaGeneracion;
	}

	public void setFechaGeneracion(LocalDateTime fechaGeneracion) {
		this.fechaGeneracion = fechaGeneracion;
	}

	public Integer getPersonasDistintas() {
		return personasDistintas;
	}

	public void setPersonasDistintas(Integer personasDistintas) {
		this.personasDistintas = personasDistintas;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public List<ReporteDetalle> getDetalles() {
		return detalles;
	}

	public void setDetalles(List<ReporteDetalle> detalles) {
		this.detalles = detalles;
	}
}
