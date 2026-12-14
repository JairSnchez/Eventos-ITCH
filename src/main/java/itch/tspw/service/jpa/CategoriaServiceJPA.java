package itch.tspw.service.jpa;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import itch.tspw.model.Categoria;
import itch.tspw.repository.CategoriaRepository;
import itch.tspw.service.ICategoriaService;

@Service
public class CategoriaServiceJPA implements ICategoriaService {

	@Autowired
	private CategoriaRepository repoCategoria;

	@Override
	public List<Categoria> buscarTodasCategorias() {
		return repoCategoria.findAll();
	}

	@Override
	public Categoria buscarPorId(Integer id) {
		return repoCategoria.findById(id).orElse(null);
	}

	@Override
	public List<Categoria> buscarPorNombre(String nombre) {
		return repoCategoria.findByNombreContainingIgnoreCase(nombre);
	}

	@Override
	public void guardarCategoria(Categoria categoria) {
		repoCategoria.save(categoria);
	}

	@Override
	public void eliminarCategoria(Integer id) {
		repoCategoria.deleteById(id);
	}

	@Override
	public List<Categoria> buscarCategoriasActivas() {
		return repoCategoria.findByEstado(1);
	}
}
