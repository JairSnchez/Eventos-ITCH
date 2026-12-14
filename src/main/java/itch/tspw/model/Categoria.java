package itch.tspw.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categoria")
public class Categoria {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, length = 100)
	private String nombre;

	@Column(length = 255)
	private String descripcion;

	// Color (por ejemplo un hex "#FF5733") para identificar visualmente la categoria
	@Column(length = 20)
	private String colorIdentificador;

	// 1 = ACTIVO, 0 = INACTIVO
	@Column(nullable = false)
	private Integer estado = 1;

	public Categoria() {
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

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public String getColorIdentificador() {
		return colorIdentificador;
	}

	public void setColorIdentificador(String colorIdentificador) {
		this.colorIdentificador = colorIdentificador;
	}

	public Integer getEstado() {
		return estado;
	}

	public void setEstado(Integer estado) {
		this.estado = estado;
	}

	@Override
	public String toString() {
		return "Categoria [id=" + id + ", nombre=" + nombre + ", descripcion=" + descripcion
				+ ", colorIdentificador=" + colorIdentificador + ", estado=" + estado + "]";
	}
}
