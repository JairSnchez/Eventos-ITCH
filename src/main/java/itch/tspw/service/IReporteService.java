package itch.tspw.service;

import java.time.LocalDate;
import java.util.List;

import itch.tspw.model.Reporte;
import itch.tspw.model.TipoReporte;
import itch.tspw.model.Usuario;

public interface IReporteService {

	// Calcula el reporte sin guardarlo (vista previa). Los filtros vacios no filtran nada.
	Reporte previsualizar(TipoReporte tipo, LocalDate desde, LocalDate hasta, String evento, String categoria,
						  String organizador, Usuario usuario);

	// Calcula y guarda el reporte con sus renglones
	Reporte generar(TipoReporte tipo, LocalDate desde, LocalDate hasta, String evento, String categoria,
					String organizador, Usuario usuario);

	// Administrador: todos los reportes. Organizador: solo los que genero.
	List<Reporte> buscarReportesDe(Usuario usuario);

	Reporte buscarPorId(Integer id);
}
