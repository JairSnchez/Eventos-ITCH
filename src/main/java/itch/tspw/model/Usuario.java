package itch.tspw.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Cuenta de usuario del sistema: acceso (login), rol y destinatario de las notificaciones.
// El password se guarda cifrado con BCrypt; nunca se incluye en toString().
@Entity
@Table(name = "usuario")
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, length = 150)
	private String nombre;

	@Column(length = 150)
	private String apellidos;

	// Telefono de contacto (opcional), como en el proyecto de referencia
	@Column(length = 20)
	private String telefono;

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = telefono;
	}

	@Column(nullable = false, unique = true, length = 150)
	private String correo;

	// Nullable en la columna solo para no romper cuentas creadas antes de existir login; el seed las completa.
	@Column(unique = true, length = 60)
	private String username;

	@Column(length = 100)
	private String password;

	// RFC del invitado (13 caracteres; las cuentas antiguas tienen 12): se usa como matricula
	@Column(unique = true, length = 13)
	private String rfc;

	@Column(length = 100)
	private String fotografia;

	@Column
	private LocalDateTime ultimoAcceso;

	// Las cuentas sin foto usan la imagen por defecto
	public String getFotografia() {
		return fotografia != null && !fotografia.isBlank() ? fotografia : "noImagen.jpg";
	}

	public void setFotografia(String fotografia) {
		this.fotografia = fotografia;
	}

	public LocalDateTime getUltimoAcceso() {
		return ultimoAcceso;
	}

	public void setUltimoAcceso(LocalDateTime ultimoAcceso) {
		this.ultimoAcceso = ultimoAcceso;
	}

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private RolUsuario rol;

	// 1 = cuenta activa. Si no es 1, no puede iniciar sesion.
	@Column
	private Integer estatus = 1;

	@Column
	private LocalDateTime fechaRegistro;

	// true cuando la contrasena es temporal y el usuario debe cambiarla antes de usar el sistema
	@Column(nullable = false)
	private boolean debeCambiarPassword = false;

	public Usuario() {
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

	public String getApellidos() {
		return apellidos;
	}

	public void setApellidos(String apellidos) {
		this.apellidos = apellidos;
	}

	public String getCorreo() {
		return correo;
	}

	public void setCorreo(String correo) {
		this.correo = correo;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	// Nunca se envia el hash de la contrasena en las respuestas JSON (p. ej. /api/usuarios)
	@JsonIgnore
	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getRfc() {
		return rfc;
	}

	public void setRfc(String rfc) {
		this.rfc = rfc;
	}

	public RolUsuario getRol() {
		return rol;
	}

	public void setRol(RolUsuario rol) {
		this.rol = rol;
	}

	public Integer getEstatus() {
		return estatus;
	}

	public void setEstatus(Integer estatus) {
		this.estatus = estatus;
	}

	public LocalDateTime getFechaRegistro() {
		return fechaRegistro;
	}

	public void setFechaRegistro(LocalDateTime fechaRegistro) {
		this.fechaRegistro = fechaRegistro;
	}

	public boolean isDebeCambiarPassword() {
		return debeCambiarPassword;
	}

	public void setDebeCambiarPassword(boolean debeCambiarPassword) {
		this.debeCambiarPassword = debeCambiarPassword;
	}

	// Nombre para mostrar: nombre y apellidos
	public String getNombreCompleto() {
		return apellidos == null || apellidos.isBlank() ? nombre : nombre + " " + apellidos;
	}

	@Override
	public String toString() {
		return "Usuario [id=" + id + ", username=" + username + ", rol=" + rol + ", correo=" + correo + "]";
	}
}
