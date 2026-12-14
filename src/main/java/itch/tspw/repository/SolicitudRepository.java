package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.EstadoSolicitud;
import itch.tspw.model.SolicitudInscripcion;

public interface SolicitudRepository extends JpaRepository<SolicitudInscripcion, Integer> {

	List<SolicitudInscripcion> findByUsuarioIdOrderByFechaSolicitudDesc(Integer idUsuario);

	List<SolicitudInscripcion> findAllByOrderByFechaSolicitudDesc();

	boolean existsByUsuarioIdAndEventoIdAndEstado(Integer idUsuario, Integer idEvento, EstadoSolicitud estado);
}
