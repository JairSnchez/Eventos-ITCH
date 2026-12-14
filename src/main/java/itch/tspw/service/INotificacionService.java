package itch.tspw.service;

import java.util.List;

import itch.tspw.model.Notificacion;
import itch.tspw.model.TipoNotificacion;

public interface INotificacionService {

	Notificacion enviar(Integer idUsuario, String titulo, String mensaje, TipoNotificacion tipo);

	List<Notificacion> buscarPorUsuario(Integer idUsuario);

	long contarNoLeidas(Integer idUsuario);

	Notificacion marcarLeida(Integer id);
}
