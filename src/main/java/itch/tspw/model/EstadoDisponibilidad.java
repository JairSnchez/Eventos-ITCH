package itch.tspw.model;

// Estado del registro de Agenda. Solo OCUPADO reserva el espacio:
//  - OCUPADO:    el espacio esta reservado en ese horario; bloquea otras reservas OCUPADO que se crucen.
//  - DISPONIBLE: el registro existe (fecha/hora del evento) pero NO reserva el espacio; no bloquea a nadie.
//  - CANCELADO:  reserva cancelada; tampoco bloquea.
public enum EstadoDisponibilidad {
	OCUPADO,
	DISPONIBLE,
	CANCELADO
}
