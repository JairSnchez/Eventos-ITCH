package itch.tspw.service;

import java.util.List;

import itch.tspw.model.Asistencia;
import itch.tspw.model.CodigoQR;
import itch.tspw.model.Inscripcion;

public interface ICodigoQRService {

	// El QR de cada dia efectivo de una inscripcion INSCRITA (los crea si faltan)
	List<CodigoQR> deInscripcion(Inscripcion inscripcion);

	// Busca el QR por su codigo (sin registrar nada)
	CodigoQR buscarPorCodigo(String codigo);

	// Registra la asistencia de hoy con el codigo (de un solo uso y solo para su dia)
	Asistencia validarYRegistrarAsistencia(String codigo);

	// Imagen PNG (data URI) del QR que abre la pantalla de registro de ese codigo
	String imagen(CodigoQR qr);
}
