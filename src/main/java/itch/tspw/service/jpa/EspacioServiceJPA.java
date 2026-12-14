package itch.tspw.service.jpa;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import itch.tspw.model.Espacio;
import itch.tspw.repository.EspacioRepository;
import itch.tspw.service.IEspacioService;

@Service
public class EspacioServiceJPA implements IEspacioService {

	@Autowired
	private EspacioRepository repoEspacio;

	@Override
	public List<Espacio> buscarTodosEspacios() {
		return repoEspacio.findAll();
	}

	@Override
	public Espacio buscarPorId(Integer id) {
		return repoEspacio.findById(id).orElse(null);
	}

	@Override
	public List<Espacio> buscarPorNombre(String nombre) {
		return repoEspacio.findByNombreContainingIgnoreCase(nombre);
	}

	@Override
	public void guardarEspacio(Espacio espacio) {
		repoEspacio.save(espacio);
	}

	@Override
	public void eliminarEspacio(Integer id) {
		repoEspacio.deleteById(id);
	}
	@Override
	public List<Espacio> buscarEspaciosReservables() {
		return repoEspacio.findByActivoAndEstado(1, itch.tspw.model.EstadoEspacio.DISPONIBLE);
	}

	@Override
	public List<Espacio> buscarEspaciosActivos() {
		return repoEspacio.findByActivo(1);
	}
}
