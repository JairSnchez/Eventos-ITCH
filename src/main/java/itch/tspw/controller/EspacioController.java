package itch.tspw.controller;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Espacio;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.IEspacioService;

@Controller
@RequestMapping("/espacio")
public class EspacioController {

	@Autowired
	private IEspacioService espacioService;

	@Autowired
	private itch.tspw.repository.EspacioRepository espacioRepository;

	@Autowired
	private itch.tspw.repository.EventoRepository eventoRepository;

	@Autowired
	private IAgendaService agendaService;

	// Carpeta (fuera del classpath) donde se guardan las imagenes subidas desde el formulario
	@Value("${app.upload.imagenes:/data/uploads/imagenes}")
	private String carpetaImagenes;

	@GetMapping("/listarespacio")
	public String listarEspacio(Model model) {
		model.addAttribute("listaEspacio", espacioService.buscarEspaciosActivos());
		return "espacio/listaEspacio";
	}

	@GetMapping("/crearespacio")
	public String crearEspacio(Model model) {
		model.addAttribute("espacio", new Espacio());
		return "espacio/formEspacio";
	}

	@GetMapping("/editarespacio/{id}")
	public String editarEspacio(@PathVariable("id") Integer id, Model model) {
		model.addAttribute("espacio", espacioService.buscarPorId(id));
		return "espacio/formEspacio";
	}

	@PostMapping("/guardar")
	public String guardarEspacio(Espacio espacio, BindingResult binding,
								  @RequestParam(value = "archivoFoto", required = false) MultipartFile archivoFoto,
								  Model model, RedirectAttributes attributes) {

		// Todos los campos son obligatorios (la foto es opcional: si no hay, se usa noImagen.jpg)
		List<String> errores = new java.util.ArrayList<>();
		if (espacio.getNombre() == null || espacio.getNombre().isBlank()) {
			errores.add("El nombre es obligatorio");
		} else if (espacio.getNombre().length() > 100) {
			errores.add("El nombre no puede pasar de 100 caracteres");
		}
		if (binding.hasFieldErrors("tipo") || espacio.getTipo() == null) {
			errores.add("El tipo es obligatorio");
		}
		if (binding.hasFieldErrors("capacidad")) {
			errores.add("La capacidad debe ser un numero entero");
		} else if (espacio.getCapacidad() == null || espacio.getCapacidad() < 1) {
			errores.add("La capacidad es obligatoria y debe ser mayor a 0");
		}
		if (espacio.getEsAlAireLibre() == null) {
			espacio.setEsAlAireLibre(false);
		}
		if (espacio.getUbicacionFisica() == null || espacio.getUbicacionFisica().isBlank()) {
			errores.add("La ubicacion fisica es obligatoria");
		} else if (espacio.getUbicacionFisica().length() > 150) {
			errores.add("La ubicacion fisica no puede pasar de 150 caracteres");
		}
		// Un espacio nuevo nace DISPONIBLE; el estado solo se elige al editar
		if (espacio.getEstado() == null) {
			espacio.setEstado(itch.tspw.model.EstadoEspacio.DISPONIBLE);
		}
		Espacio mismoNombre = espacio.getNombre() == null ? null
				: espacioRepository.findFirstByNombreIgnoreCase(espacio.getNombre().trim()).orElse(null);
		if (mismoNombre != null && !mismoNombre.getId().equals(espacio.getId())) {
			// Crear con el nombre de uno eliminado lo reactiva
			if (espacio.getId() == null && mismoNombre.getActivo() == 0) {
				espacio.setId(mismoNombre.getId());
			} else {
				errores.add("Ya existe un espacio con ese nombre");
			}
		}
		// La capacidad no puede quedar por debajo del cupo de un evento suyo
		List<itch.tspw.model.Evento> susEventos = espacio.getId() == null ? List.of()
				: eventoRepository.findByEspacioId(espacio.getId());
		if (espacio.getCapacidad() != null) {
			susEventos.stream().filter(e -> e.getCupoMaximo() != null && e.getCupoMaximo() > espacio.getCapacidad())
					.findFirst().ifPresent(e -> errores.add("La capacidad no puede ser menor que el cupo ("
							+ e.getCupoMaximo() + ") del evento \"" + e.getTitulo() + "\""));
		}
		espacio.setActivo(1);
		if (archivoFoto != null && !archivoFoto.isEmpty()) {
			String tipoArchivo = archivoFoto.getContentType();
			if (tipoArchivo == null || !tipoArchivo.startsWith("image/")) {
				errores.add("El archivo de la foto debe ser una imagen");
			}
		}

		// En mantenimiento se permite aunque tenga horarios vigentes (puede ser una emergencia), pero se avisa
		int agendasVigentes = espacio.getId() == null ? 0
				: agendaService.buscarVigentesPorEspacio(espacio.getId()).size();

		if (!errores.isEmpty()) {
			// Para mostrar la foto actual al volver al formulario (el archivo elegido no se puede conservar)
			if (espacio.getId() != null) {
				Espacio existente = espacioService.buscarPorId(espacio.getId());
				espacio.setFotoLugar(existente != null ? existente.getFotoLugar() : "noImagen.jpg");
			}
			model.addAttribute("errores", errores);
			return "espacio/formEspacio";
		}


		// Nombre de la foto anterior (solo si se esta editando) para borrarla si se reemplaza
		String fotoAnterior = null;

		// Si el usuario eligio un archivo nuevo, lo guardamos en disco y usamos ese nombre
		if (archivoFoto != null && !archivoFoto.isEmpty()) {
			try {
				if (espacio.getId() != null) {
					Espacio existente = espacioService.buscarPorId(espacio.getId());
					if (existente != null) {
						fotoAnterior = existente.getFotoLugar();
					}
				}
				String nombreGuardado = guardarImagenEnDisco(archivoFoto);
				espacio.setFotoLugar(nombreGuardado);
			} catch (IOException e) {
				e.printStackTrace();
				espacio.setFotoLugar("noImagen.jpg");
			}
		} else if (espacio.getId() != null) {
			// Esta editando y no eligio una foto nueva: conservamos la que ya tenia
			Espacio existente = espacioService.buscarPorId(espacio.getId());
			espacio.setFotoLugar(existente != null ? existente.getFotoLugar() : "noImagen.jpg");
		} else {
			// Espacio nuevo, sin foto seleccionada
			espacio.setFotoLugar("noImagen.jpg");
		}

		espacio.setNombre(espacio.getNombre().trim());
		espacioService.guardarEspacio(espacio);
		// Cambiar "al aire libre" actualiza sus eventos
		susEventos.forEach(e -> {
			e.setEsAlAireLibre(espacio.getEsAlAireLibre());
			eventoRepository.save(e);
		});

		// Ya guardado el espacio con la foto nueva, borramos la vieja de la carpeta
		if (fotoAnterior != null && !fotoAnterior.equals(espacio.getFotoLugar())) {
			eliminarImagenDeDisco(fotoAnterior);
		}

		String msg = "Espacio guardado correctamente";
		if (agendasVigentes > 0 && espacio.getEstado() == itch.tspw.model.EstadoEspacio.MANTENIMIENTO) {
			msg += ". Aviso: el espacio esta en mantenimiento y tiene " + agendasVigentes
					+ " registro(s) de agenda vigente(s); reprogramalos o cancelalos en Agenda";
		}
		attributes.addFlashAttribute("msg", msg);
		return "redirect:/espacio/listarespacio";
	}

	// Guarda el archivo subido en la carpeta externa de imagenes y regresa el nombre con el que quedo guardado
	private String guardarImagenEnDisco(MultipartFile archivo) throws IOException {

		File carpeta = new File(carpetaImagenes);
		if (!carpeta.exists()) {
			carpeta.mkdirs();
		}

		String nombreOriginal = archivo.getOriginalFilename();
		String extension = "";
		if (nombreOriginal != null && nombreOriginal.contains(".")) {
			extension = nombreOriginal.substring(nombreOriginal.lastIndexOf('.'));
		}

		// Nombre unico para que no se pisen fotos de distintos espacios
		String nombreGuardado = UUID.randomUUID().toString() + extension;

		Path destino = Paths.get(carpetaImagenes, nombreGuardado);
		Files.write(destino, archivo.getBytes());

		return nombreGuardado;
	}

	// Elimina el archivo de imagen de la carpeta externa, salvo que sea la imagen por defecto
	private void eliminarImagenDeDisco(String nombreImagen) {
		if (nombreImagen == null || nombreImagen.isBlank() || nombreImagen.equals("noImagen.jpg")) {
			return; // no hay foto propia que borrar
		}

		try {
			Path archivo = Paths.get(carpetaImagenes, nombreImagen);
			boolean borrado = Files.deleteIfExists(archivo);
			if (borrado) {
				System.out.println("Imagen eliminada de disco: " + archivo);
			} else {
				System.out.println("No se encontro el archivo de imagen: " + archivo);
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	@GetMapping("/detalle/{id}")
	public String detalleEspacio(@PathVariable("id") Integer id, Model model) {
		model.addAttribute("espacio", espacioService.buscarPorId(id));
		return "espacio/detalleEspacio";
	}

	@PostMapping("/eliminar/{id}")
	public String eliminarEspacio(@PathVariable("id") Integer id, RedirectAttributes attributes) {

		Espacio espacio = espacioService.buscarPorId(id);
		if (espacio == null) {
			attributes.addFlashAttribute("msg", "El espacio no existe");
		} else if (!eventoRepository.findByEspacioId(id).isEmpty()) {
			attributes.addFlashAttribute("msg", "No se puede eliminar: este espacio tiene eventos");
		} else {
			espacio.setActivo(0);
			espacioService.guardarEspacio(espacio);
			attributes.addFlashAttribute("msg", "Espacio eliminado correctamente");
		}
		return "redirect:/espacio/listarespacio";
	}

	// Busqueda rapida por nombre, ID, tipo (AULA, AUDITORIO, CANCHA...) o capacidad
	@GetMapping("/buscar")
	public String buscarEspacio(@RequestParam(value = "q", required = false) String q, Model model) {
		String buscado = itch.tspw.web.Busqueda.limpiar(q);
		List<Espacio> resultado = espacioService.buscarEspaciosActivos().stream()
				// ID y capacidad son numeros: coinciden solo si son exactamente lo escrito (4 no encuentra 40)
				.filter(e -> itch.tspw.web.Busqueda.coincideId(buscado, e.getId())
						|| itch.tspw.web.Busqueda.coincideId(buscado, e.getCapacidad())
						|| itch.tspw.web.Busqueda.coincideTexto(buscado,
								e.getNombre(),
								e.getTipo() != null ? e.getTipo().name() : null))
				.toList();

		model.addAttribute("listaEspacio", resultado);
		model.addAttribute("q", q);
		return "espacio/listaEspacio";
	}
}
