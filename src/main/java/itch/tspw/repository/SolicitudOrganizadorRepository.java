package itch.tspw.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.EstadoSolicitud;
import itch.tspw.model.SolicitudOrganizador;

public interface SolicitudOrganizadorRepository extends JpaRepository<SolicitudOrganizador, Integer> {

	List<SolicitudOrganizador> findAllByOrderByFechaSolicitudDesc();

	List<SolicitudOrganizador> findByUsuarioIdOrderByFechaSolicitudDesc(Integer idUsuario);

	boolean existsByUsuarioIdAndEstado(Integer idUsuario, EstadoSolicitud estado);
}
