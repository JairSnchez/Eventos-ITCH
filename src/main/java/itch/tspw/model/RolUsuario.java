package itch.tspw.model;

// Roles del sistema. Cada cuenta tiene exactamente uno.
public enum RolUsuario {
	INVITADO("persona externa; se inscribe con solicitud"),
	ESTUDIANTE("se inscribe directamente"),
	DOCENTE("se inscribe con solicitud y consulta asistencias de alumnos"),
	ORGANIZADOR("administra sus eventos"),
	ADMINISTRADOR("todo el sistema");

	private final String descripcion;

	RolUsuario(String descripcion) {
		this.descripcion = descripcion;
	}

	public String getDescripcion() {
		return descripcion;
	}
}
