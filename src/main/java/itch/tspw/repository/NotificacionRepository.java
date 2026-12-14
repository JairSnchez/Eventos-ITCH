package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.Notificacion;

public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {

	List<Notificacion> findByUsuarioIdOrderByFechaEnvioDesc(Integer idUsuario);

	long countByUsuarioIdAndLeidoFalse(Integer idUsuario);

	// Notificaciones pendientes de leer en todo el sistema (contador del administrador)
	long countByLeidoFalse();
}
