package itch.tspw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "espacio")
public class Espacio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, length = 100)
	private String nombre;

	// Nombre del archivo de imagen del espacio, guardado fuera del proyecto
	// (misma idea que en empleos/Vacante, para que Docker pueda montar la carpeta).
	@Column(length = 255)
	private String fotoLugar = "noImagen.jpg";

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private TipoEspacio tipo;

	@Column
	private Integer capacidad;

	@Column(nullable = false)
	private Boolean esAlAireLibre = false;

	@Column(length = 150)
	private String ubicacionFisica;

	// Estado operativo del espacio (no confundir con el campo "activo" de abajo)
	@Enumerated(EnumType.STRING)
	@Column(length = 20, nullable = false)
	private EstadoEspacio estado = EstadoEspacio.DISPONIBLE;

	// La tabla de requisitos lista dos columnas llamadas "estado" para Espacio:
	// una de disponibilidad (DISPONIBLE/MANTENIMIENTO, de arriba) y otra generica
	// de catalogo (ACTIVO 1 / INACTIVO 0). Como una clase Java no puede tener dos
	// campos con el mismo nombre, a esta segunda se le puso el nombre "activo".
	@Column(nullable = false)
	private Integer activo = 1;

	public Espacio() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getFotoLugar() {
		return fotoLugar;
	}

	public void setFotoLugar(String fotoLugar) {
		this.fotoLugar = fotoLugar;
	}

	public TipoEspacio getTipo() {
		return tipo;
	}

	public void setTipo(TipoEspacio tipo) {
		this.tipo = tipo;
	}

	public Integer getCapacidad() {
		return capacidad;
	}

	public void setCapacidad(Integer capacidad) {
		this.capacidad = capacidad;
	}

	public Boolean getEsAlAireLibre() {
		return esAlAireLibre;
	}

	public void setEsAlAireLibre(Boolean esAlAireLibre) {
		this.esAlAireLibre = esAlAireLibre;
	}

	public String getUbicacionFisica() {
		return ubicacionFisica;
	}

	public void setUbicacionFisica(String ubicacionFisica) {
		this.ubicacionFisica = ubicacionFisica;
	}

	public EstadoEspacio getEstado() {
		return estado;
	}

	public void setEstado(EstadoEspacio estado) {
		this.estado = estado;
	}

	public Integer getActivo() {
		return activo;
	}

	public void setActivo(Integer activo) {
		this.activo = activo;
	}

	@Override
	public String toString() {
		return "Espacio [id=" + id + ", nombre=" + nombre + ", fotoLugar=" + fotoLugar + ", tipo=" + tipo
				+ ", capacidad=" + capacidad + ", esAlAireLibre=" + esAlAireLibre + ", ubicacionFisica="
				+ ubicacionFisica + ", estado=" + estado + ", activo=" + activo + "]";
	}
}
