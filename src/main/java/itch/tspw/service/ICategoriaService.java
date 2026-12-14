package itch.tspw.service;

import java.util.List;

import itch.tspw.model.Categoria;

public interface ICategoriaService {

	List<Categoria> buscarTodasCategorias();
	// Solo las categorias con estado = 1 (ACTIVO). Se usa para no dejar elegir
    // una categoria inactiva al crear o editar un Evento.
	List<Categoria> buscarCategoriasActivas();

	Categoria buscarPorId(Integer id);

	List<Categoria> buscarPorNombre(String nombre);

	void guardarCategoria(Categoria categoria);

	void eliminarCategoria(Integer id);
}
