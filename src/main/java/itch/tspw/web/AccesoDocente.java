package itch.tspw.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import itch.tspw.model.RolUsuario;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.security.UsuarioPrincipal;

// Pantalla "Mis constancias": el docente y el organizador solo la tienen si estan inscritos a algo.
@Component
public class AccesoDocente {

	public static final String MENSAJE_NO_PARTICIPA =
			"Podras consultar tus constancias cuando te inscribas a algun evento.";

	@Autowired
	private InscripcionRepository inscripcionRepository;

	public boolean puedeVerMisRegistros() {
		UsuarioPrincipal p = Sesion.actual();
		if (p == null || (p.getRol() != RolUsuario.DOCENTE && p.getRol() != RolUsuario.ORGANIZADOR)) {
			return true;
		}
		return inscripcionRepository.existsByEstudianteUsuarioId(p.getIdUsuario());
	}
}
