package itch.tspw.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Formulario web para validar el codigo QR escaneado en la entrada.
public class ValidarQRForm {

	@NotBlank(message = "El codigo QR es obligatorio.")
	@Size(max = 200, message = "El codigo QR no puede tener mas de 200 caracteres.")
	private String token;

	public String getToken() {
		return token;
	}

	public void setToken(String token) {
		this.token = token;
	}
}
