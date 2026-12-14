package itch.tspw.web.form;

import itch.tspw.model.TipoNotificacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Formulario web para enviar una notificacion a un usuario.
public class NotificacionForm {

	@NotNull(message = "Selecciona un usuario.")
	private Integer idUsuario;

	@NotBlank(message = "El titulo es obligatorio.")
	@Size(max = 150, message = "El titulo no puede tener mas de 150 caracteres.")
	private String titulo;

	@NotBlank(message = "El mensaje es obligatorio.")
	@Size(max = 1000, message = "El mensaje no puede tener mas de 1000 caracteres.")
	private String mensaje;

	@NotNull(message = "Selecciona el tipo de notificacion.")
	private TipoNotificacion tipo;

	public Integer getIdUsuario() {
		return idUsuario;
	}

	public void setIdUsuario(Integer idUsuario) {
		this.idUsuario = idUsuario;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getMensaje() {
		return mensaje;
	}

	public void setMensaje(String mensaje) {
		this.mensaje = mensaje;
	}

	public TipoNotificacion getTipo() {
		return tipo;
	}

	public void setTipo(TipoNotificacion tipo) {
		this.tipo = tipo;
	}
}
