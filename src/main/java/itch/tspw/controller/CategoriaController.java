package itch.tspw.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Categoria;
import itch.tspw.service.ICategoriaService;

@Controller
@RequestMapping("/categoria")
public class CategoriaController {

	@Autowired
	private ICategoriaService categoriaService;

	@Autowired
	private itch.tspw.repository.CategoriaRepository categoriaRepository;

	@Autowired
	private itch.tspw.repository.EventoRepository eventoRepository;

	@GetMapping("/listarcategoria")
	public String listarCategoria(Model model) {
		model.addAttribute("listaCategoria", categoriaService.buscarCategoriasActivas());
		return "categoria/listaCategoria";
	}

	@GetMapping("/crearcategoria")
	public String crearCategoria(Model model) {
		model.addAttribute("categoria", new Categoria());
		return "categoria/formCategoria";
	}

	@GetMapping("/editarcategoria/{id}")
	public String editarCategoria(@PathVariable("id") Integer id, Model model) {
		model.addAttribute("categoria", categoriaService.buscarPorId(id));
		return "categoria/formCategoria";
	}

	@PostMapping("/guardar")
	public String guardarCategoria(Categoria categoria, BindingResult binding, Model model,
								   RedirectAttributes attributes) {

		// Todos los campos son obligatorios
		List<String> errores = new java.util.ArrayList<>();
		if (categoria.getNombre() == null || categoria.getNombre().isBlank()) {
			errores.add("El nombre es obligatorio");
		} else if (categoria.getNombre().length() > 100) {
			errores.add("El nombre no puede pasar de 100 caracteres");
		}
		if (categoria.getDescripcion() == null || categoria.getDescripcion().isBlank()) {
			errores.add("La descripcion es obligatoria");
		} else if (categoria.getDescripcion().length() > 255) {
			errores.add("La descripcion no puede pasar de 255 caracteres");
		}
		if (categoria.getColorIdentificador() == null || categoria.getColorIdentificador().isBlank()) {
			errores.add("El color identificador es obligatorio");
		} else if (!categoria.getColorIdentificador().matches("^#[0-9a-fA-F]{6}$")) {
			errores.add("El color debe tener formato hexadecimal, por ejemplo #FF5733");
		}
		Categoria mismoNombre = categoria.getNombre() == null ? null
				: categoriaRepository.findFirstByNombreIgnoreCase(categoria.getNombre().trim()).orElse(null);
		if (mismoNombre != null && !mismoNombre.getId().equals(categoria.getId())) {
			// Crear con el nombre de una eliminada la reactiva
			if (categoria.getId() == null && mismoNombre.getEstado() == 0) {
				categoria.setId(mismoNombre.getId());
			} else {
				errores.add("Ya existe una categoria con ese nombre");
			}
		}

		if (!errores.isEmpty()) {
			model.addAttribute("errores", errores);
			return "categoria/formCategoria";
		}

		categoria.setNombre(categoria.getNombre().trim());
		categoria.setEstado(1);
		categoriaService.guardarCategoria(categoria);
		attributes.addFlashAttribute("msg", "Categoria guardada correctamente");
		return "redirect:/categoria/listarcategoria";
	}

	@GetMapping("/detalle/{id}")
	public String detalleCategoria(@PathVariable("id") Integer id, Model model) {
		model.addAttribute("categoria", categoriaService.buscarPorId(id));
		return "categoria/detalleCategoria";
	}

	@PostMapping("/eliminar/{id}")
	public String eliminarCategoria(@PathVariable("id") Integer id, RedirectAttributes attributes) {
		Categoria categoria = categoriaService.buscarPorId(id);
		if (categoria == null) {
			attributes.addFlashAttribute("msg", "La categoria no existe");
		} else if (eventoRepository.countByCategoriaId(id) > 0) {
			attributes.addFlashAttribute("msg", "No se puede eliminar: esta categoria tiene eventos");
		} else {
			categoria.setEstado(0);
			categoriaService.guardarCategoria(categoria);
			attributes.addFlashAttribute("msg", "Categoria eliminada correctamente");
		}
		return "redirect:/categoria/listarcategoria";
	}

	// Busca por id (si el criterio es numerico) o por nombre (si es texto)
	@GetMapping("/buscar")
	public String buscarCategoria(@RequestParam(value = "criterio", required = false) String criterio, Model model) {
		List<Categoria> resultado;

		if (criterio == null || criterio.isBlank()) {
			resultado = categoriaService.buscarCategoriasActivas();
		} else if (criterio.matches("\\d{1,9}")) {
			Categoria c = categoriaService.buscarPorId(Integer.valueOf(criterio));
			resultado = c != null ? List.of(c) : List.of();
		} else {
			resultado = categoriaService.buscarPorNombre(criterio);
		}
		resultado = resultado.stream().filter(c -> c.getEstado() == 1).toList();

		model.addAttribute("listaCategoria", resultado);
		model.addAttribute("criterio", criterio);
		return "categoria/listaCategoria";
	}
}
