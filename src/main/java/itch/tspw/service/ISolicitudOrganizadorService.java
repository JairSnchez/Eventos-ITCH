package itch.tspw.service;

import java.util.List;

import itch.tspw.model.SolicitudOrganizador;

public interface ISolicitudOrganizadorService {

	// Lanza IllegalStateException si la cuenta no puede pedir el cambio o ya tiene una solicitud pendiente
	SolicitudOrganizador solicitar(Integer idUsuario, String motivo);

	List<SolicitudOrganizador> buscarTodas();

	List<SolicitudOrganizador> buscarDeUsuario(Integer idUsuario);

	SolicitudOrganizador buscarPorId(Integer id);

	void aceptar(Integer idSolicitud);

	void rechazar(Integer idSolicitud);
}
