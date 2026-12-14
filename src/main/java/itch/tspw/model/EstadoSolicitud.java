package itch.tspw.model;

public enum EstadoSolicitud {
	PENDIENTE,
	APROBADA,
	RECHAZADA,
	// Solicitud de inscripcion antigua que ya se paso a la tabla de inscripciones
	MIGRADA
}
