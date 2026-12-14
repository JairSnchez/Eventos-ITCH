package itch.tspw.model;

// Punto 12: opciones que el organizador puede elegir cuando un evento esta en riesgo por clima.
public enum AccionOrganizador {
	MANTENER("Mantener el evento"),
	CAMBIAR_UBICACION("Cambiar la ubicacion"),
	REPROGRAMAR("Reprogramar el evento"),
	CANCELAR("Cancelar el evento");

	private final String etiqueta;

	AccionOrganizador(String etiqueta) {
		this.etiqueta = etiqueta;
	}

	public String getEtiqueta() {
		return etiqueta;
	}
}
