package itch.tspw.service;

import java.nio.file.Path;
import java.util.List;

import itch.tspw.model.Constancia;

public interface IConstanciaService {

	// Cuantas se crearon, cuantos ya tenian y cuantos no llegaron al minimo de asistencia
	record Resultado(int nuevas, int existentes, int noCumplen) {
	}

	// Constancias de los inscritos de un evento FINALIZADO (se puede repetir sin duplicar)
	Resultado generarDeEvento(Integer idEvento);

	// El PDF de la constancia; si el archivo se borro, se vuelve a crear
	Path pdf(Constancia constancia);

	List<Constancia> buscarPorEvento(Integer idEvento);
}
