package itch.tspw.service;

import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Evento;

// Alta, edicion y baja de eventos con sus efectos (avisos, inscripciones y agenda).
public interface IGestionEventoService {

	record DatosEvento(Integer id, String titulo, String descripcion, Integer idCategoria, Integer idEspacio,
			Integer idOrganizador, Integer cupoMaximo, Integer porcentajeAsistencia, EstadoEvento estado) {
	}

	// Lanza DatosInvalidos si no cumple las reglas
	Evento guardar(DatosEvento datos);

	// Borrado real: solo sin agenda ni inscripciones
	void eliminar(Evento evento);
}
