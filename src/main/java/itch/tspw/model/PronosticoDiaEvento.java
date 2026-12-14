package itch.tspw.model;

import java.time.LocalDate;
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

// Riesgo meteorologico de UN dia de un evento al aire libre (pronostico de Open-Meteo).
// Si el evento dura 3 dias, hay 3 registros. El riesgo lo marca lluvia, viento, rafagas o tormenta.
@Entity
@Table(name = "pronostico_dia_evento")
public class PronosticoDiaEvento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "idEvento", nullable = false)
	private Evento evento;

	@Column(nullable = false)
	private LocalDate fechaPronostico;

	// Grados Celsius (maxima del dia)
	private Double temperaturaMaxima;

	// Probabilidad maxima de precipitacion del dia (0 a 100)
	private Integer probabilidadLluvia;

	@Column(length = 150)
	private String condicionClimatica;

	// Km/h (maxima del dia)
	private Double velocidadVientoMaxima;

	// Km/h (maxima del dia)
	private Double rafagasMaximas;

	@Column(nullable = false)
	private LocalDateTime fechaConsulta;

	// true = ese dia hay riesgo meteorologico para el evento
	@Column(nullable = false)
	private Boolean riesgoMeteorologico = false;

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

	public LocalDate getFechaPronostico() {
		return fechaPronostico;
	}

	public void setFechaPronostico(LocalDate fechaPronostico) {
		this.fechaPronostico = fechaPronostico;
	}

	public Double getTemperaturaMaxima() {
		return temperaturaMaxima;
	}

	public void setTemperaturaMaxima(Double temperaturaMaxima) {
		this.temperaturaMaxima = temperaturaMaxima;
	}

	public Integer getProbabilidadLluvia() {
		return probabilidadLluvia;
	}

	public void setProbabilidadLluvia(Integer probabilidadLluvia) {
		this.probabilidadLluvia = probabilidadLluvia;
	}

	public String getCondicionClimatica() {
		return condicionClimatica;
	}

	public void setCondicionClimatica(String condicionClimatica) {
		this.condicionClimatica = condicionClimatica;
	}

	public Double getVelocidadVientoMaxima() {
		return velocidadVientoMaxima;
	}

	public void setVelocidadVientoMaxima(Double velocidadVientoMaxima) {
		this.velocidadVientoMaxima = velocidadVientoMaxima;
	}

	public Double getRafagasMaximas() {
		return rafagasMaximas;
	}

	public void setRafagasMaximas(Double rafagasMaximas) {
		this.rafagasMaximas = rafagasMaximas;
	}

	public LocalDateTime getFechaConsulta() {
		return fechaConsulta;
	}

	public void setFechaConsulta(LocalDateTime fechaConsulta) {
		this.fechaConsulta = fechaConsulta;
	}

	public Boolean getRiesgoMeteorologico() {
		return riesgoMeteorologico;
	}

	public void setRiesgoMeteorologico(Boolean riesgoMeteorologico) {
		this.riesgoMeteorologico = riesgoMeteorologico;
	}
}
