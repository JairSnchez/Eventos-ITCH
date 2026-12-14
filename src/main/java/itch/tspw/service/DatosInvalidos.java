package itch.tspw.service;

import java.util.List;

// Errores de captura o de reglas: se muestran todos juntos en el formulario.
public class DatosInvalidos extends RuntimeException {

	private static final long serialVersionUID = 1L;
	private final transient List<String> errores;

	public DatosInvalidos(List<String> errores) {
		super(String.join(". ", errores));
		this.errores = errores;
	}

	public DatosInvalidos(String error) {
		this(List.of(error));
	}

	public List<String> getErrores() {
		return errores;
	}
}
