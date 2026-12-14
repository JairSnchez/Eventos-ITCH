package itch.tspw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tspw.model.CodigoQR;

public interface CodigoQRRepository extends JpaRepository<CodigoQR, Integer> {

	Optional<CodigoQR> findByCodigoHash(String codigoHash);

	// Los QR que ya tiene una inscripcion (uno por dia)
	List<CodigoQR> findByInscripcionId(Integer idInscripcion);

	// QR de las inscripciones de un usuario (su cuenta vinculada al estudiante)
	List<CodigoQR> findByInscripcionEstudianteUsuarioId(Integer idUsuario);
}
