package itch.tspw.web.form;

import jakarta.validation.constraints.NotNull;

// Formulario web para inscribir un estudiante a un evento.
public class InscripcionForm {

	@NotNull(message = "Selecciona un evento.")
	private Integer idEvento;

	@NotNull(message = "Selecciona un estudiante.")
	private Integer idEstudiante;

	public Integer getIdEvento() {
		return idEvento;
	}

	public void setIdEvento(Integer idEvento) {
		this.idEvento = idEvento;
	}

	public Integer getIdEstudiante() {
		return idEstudiante;
	}

	public void setIdEstudiante(Integer idEstudiante) {
		this.idEstudiante = idEstudiante;
	}
}
