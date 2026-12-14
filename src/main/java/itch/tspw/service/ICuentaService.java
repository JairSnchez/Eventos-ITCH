package itch.tspw.service;

import org.springframework.web.multipart.MultipartFile;

import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;

// Alta y edicion de cuentas (registro publico y administracion de usuarios).
public interface ICuentaService {

	// password vacio al editar = no cambia
	record DatosCuenta(String identificador, String nombre, String apellidos, String correo, String telefono,
			String password, RolUsuario rol) {
	}

	// Registro publico: solo ESTUDIANTE o INVITADO
	Usuario registrar(DatosCuenta datos, MultipartFile foto);

	// Alta por el administrador: contrasena temporal; reactiva una cuenta dada de baja con el mismo identificador
	Usuario crear(DatosCuenta datos, MultipartFile foto);

	Usuario actualizar(Integer id, DatosCuenta datos, MultipartFile foto, boolean esPropia);

	// Toda cuenta que no es de administrador tiene su registro de participante (tabla estudiante)
	void asegurarParticipante(Usuario usuario);
}
