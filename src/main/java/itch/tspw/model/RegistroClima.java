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

// Punto 12: Clima. Cada consulta a Open-Meteo se guarda aqui con su nivel de riesgo.
@Entity
@Table(name = "clima")
public class RegistroClima {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	// Evento al que corresponde la consulta (opcional)
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "idEvento")
	private Evento evento;

	@Column(length = 100)
	private String ciudad;

	@Column(nullable = false)
	private Double latitud;

	@Column(nullable = false)
	private Double longitud;

	// Grados Celsius
	private Double temperatura;

	// Porcentaje de probabilidad de lluvia en la hora actual (0 a 100)
	private Integer probabilidadLluvia;

	@Column(length = 150)
	private String condicionClimatica;

	// Km/h
	private Double velocidadViento;

	@Column(nullable = false)
	private LocalDateTime fechaConsulta;

	@Column(nullable = false)
	private Boolean alertaRiesgo = false;

	public RegistroClima() {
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

	public String getCiudad() {
		return ciudad;
	}

	public void setCiudad(String ciudad) {
		this.ciudad = ciudad;
	}

	public Double getLatitud() {
		return latitud;
	}

	public void setLatitud(Double latitud) {
		this.latitud = latitud;
	}

	public Double getLongitud() {
		return longitud;
	}

	public void setLongitud(Double longitud) {
		this.longitud = longitud;
	}

	public Double getTemperatura() {
		return temperatura;
	}

	public void setTemperatura(Double temperatura) {
		this.temperatura = temperatura;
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

	public Double getVelocidadViento() {
		return velocidadViento;
	}

	public void setVelocidadViento(Double velocidadViento) {
		this.velocidadViento = velocidadViento;
	}

	public LocalDateTime getFechaConsulta() {
		return fechaConsulta;
	}

	public void setFechaConsulta(LocalDateTime fechaConsulta) {
		this.fechaConsulta = fechaConsulta;
	}

	public Boolean getAlertaRiesgo() {
		return alertaRiesgo;
	}

	public void setAlertaRiesgo(Boolean alertaRiesgo) {
		this.alertaRiesgo = alertaRiesgo;
	}
}
