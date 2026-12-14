package itch.tspw.service;

import itch.tspw.model.AccionOrganizador;

public interface IAccionOrganizadorService {

	// Mantener o cancelar un evento (cambiar de lugar y reprogramar se hacen en la agenda).
	// Devuelve cuantas personas recibieron aviso.
	int ejecutar(Integer idEvento, AccionOrganizador accion);
}
