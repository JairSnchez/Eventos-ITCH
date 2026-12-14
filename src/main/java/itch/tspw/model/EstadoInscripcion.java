package itch.tspw.model;

import java.util.EnumSet;
import java.util.Set;

public enum EstadoInscripcion {
	INSCRITO,
	EN_LISTA_ESPERA,
	SOLICITADA,
	SIN_CUPO,
	CANCELADO,
	RECHAZADA;

	// Registros vivos: cuentan para duplicados, choques de horario y avisos del evento
	public static final Set<EstadoInscripcion> ACTIVAS = EnumSet.of(INSCRITO, EN_LISTA_ESPERA, SOLICITADA);

	// Con lugar o en la fila (sin las solicitudes por revisar)
	public static final Set<EstadoInscripcion> CONFIRMADAS = EnumSet.of(INSCRITO, EN_LISTA_ESPERA);
}
