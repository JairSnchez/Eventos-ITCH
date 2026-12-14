package itch.tspw.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import itch.tspw.model.Categoria;
import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.ConstanciaRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.DatosInvalidos;
import itch.tspw.service.ICategoriaService;
import itch.tspw.service.IEspacioService;
import itch.tspw.service.IEventoService;
import itch.tspw.service.IGestionEventoService;
import itch.tspw.service.IGestionEventoService.DatosEvento;
import itch.tspw.service.IHorarioService;
import itch.tspw.web.DiasEvento;
import itch.tspw.web.Sesion;

@Controller
@RequestMapping("/evento")
public class EventoController {

	@Autowired
	private IEventoService eventoService;

	@Autowired
	private IGestionEventoService gestionEventoService;

	@Autowired
	private ICategoriaService categoriaService;

	@Autowired
	private IEspacioService espacioService;

	@Autowired
	private IHorarioService horarioService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private ConstanciaRepository constanciaRepository;

	@GetMapping("/listarevento")
	public String listarEvento(Model model) {
		agregarTarjetas(model, soloGestionables(eventoService.buscarTodosEventos()));
		return "evento/listaEvento";
	}

	// Horario en palabras de cada evento, para las tarjetas de la lista
	private static void agregarTarjetas(Model model, List<Evento> eventos) {
		Map<Integer, String> horarios = new HashMap<>();
		for (Evento e : eventos) {
			horarios.put(e.getId(), e.tieneHorario() ? HomeController.horario(e) : "Sin horario");
		}
		model.addAttribute("listaEvento", eventos);
		model.addAttribute("horarios", horarios);
	}

	// tipo = "nombre" | "id" | "lugar"
	@GetMapping("/buscar")
	public String buscarEvento(@RequestParam(defaultValue = "nombre") String tipo,
			@RequestParam(required = false) String criterio, Model model) {
		List<Evento> resultado;
		if (criterio == null || criterio.isBlank()) {
			resultado = eventoService.buscarTodosEventos();
		} else if (tipo.equals("id")) {
			Evento e = criterio.trim().matches("\\d{1,9}") ? eventoService.buscarPorId(Integer.valueOf(criterio.trim())) : null;
			resultado = e != null ? List.of(e) : List.of();
		} else if (tipo.equals("lugar")) {
			resultado = eventoService.buscarPorLugar(criterio.trim());
		} else {
			resultado = eventoService.buscarPorTitulo(criterio.trim());
		}
		agregarTarjetas(model, soloGestionables(resultado));
		model.addAttribute("tipo", tipo);
		model.addAttribute("criterio", criterio);
		return "evento/listaEvento";
	}

	@GetMapping("/creareventos")
	public String crearEvento(Model model) {
		return formulario(model, null, new DatosEvento(null, "", "", null, null, null, null, 100, EstadoEvento.PROGRAMADO));
	}

	@GetMapping("/editarevento/{id}")
	public String editarEvento(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Evento e = eventoService.buscarPorId(id);
		if (e == null || !Sesion.puedeGestionar(e)) {
			return eventoAjeno(attributes);
		}
		return formulario(model, e, new DatosEvento(e.getId(), e.getTitulo(), e.getDescripcion(),
				e.getCategoria() != null ? e.getCategoria().getId() : null,
				e.getEspacio() != null ? e.getEspacio().getId() : null,
				e.getOrganizadorUsuario() != null ? e.getOrganizadorUsuario().getId() : null,
				e.getCupoMaximo(), e.getPorcentajeAsistencia(), e.getEstado()));
	}

	@PostMapping("/guardar")
	public String guardarEvento(@ModelAttribute("captura") DatosEvento d, Model model, RedirectAttributes attributes) {
		Evento actual = d.id() == null ? null : eventoService.buscarPorId(d.id());
		if (d.id() != null && (actual == null || !Sesion.puedeGestionar(actual))) {
			return eventoAjeno(attributes);
		}
		// El organizador siempre queda como responsable de lo que guarda
		if (Sesion.esOrganizador()) {
			d = new DatosEvento(d.id(), d.titulo(), d.descripcion(), d.idCategoria(), d.idEspacio(), Sesion.idActual(),
					d.cupoMaximo(), d.porcentajeAsistencia(), d.estado());
		}
		try {
			Evento guardado = gestionEventoService.guardar(d);
			attributes.addFlashAttribute("msg", guardado.tieneHorario() ? "Evento guardado correctamente"
					: "Evento guardado correctamente. Agregale un horario para que se puedan inscribir");
			return "redirect:/evento/detalle/" + guardado.getId();
		} catch (DatosInvalidos e) {
			model.addAttribute("errores", e.getErrores());
			return formulario(model, d.id() == null ? null : eventoService.buscarPorId(d.id()), d);
		}
	}

	private String formulario(Model model, Evento evento, DatosEvento datos) {
		// Solo lo vigente, mas lo que el evento ya tenia asignado
		List<Categoria> categorias = new ArrayList<>(categoriaService.buscarCategoriasActivas());
		if (evento != null && evento.getCategoria() != null && !Objects.equals(evento.getCategoria().getEstado(), 1)) {
			categorias.add(evento.getCategoria());
		}
		List<Espacio> espacios = new ArrayList<>(espacioService.buscarEspaciosReservables());
		if (evento != null && evento.getEspacio() != null
				&& espacios.stream().noneMatch(e -> e.getId().equals(evento.getEspacio().getId()))) {
			espacios.add(evento.getEspacio());
		}
		List<Usuario> organizadores = new ArrayList<>(usuarioRepository.findByRol(RolUsuario.ORGANIZADOR).stream()
				.filter(u -> Objects.equals(u.getEstatus(), 1)).toList());
		if (evento != null && evento.getOrganizadorUsuario() != null
				&& organizadores.stream().noneMatch(u -> u.getId().equals(evento.getOrganizadorUsuario().getId()))) {
			organizadores.add(evento.getOrganizadorUsuario());
		}
		model.addAttribute("datos", datos);
		model.addAttribute("listaCategoria", categorias);
		model.addAttribute("listaEspacio", espacios);
		model.addAttribute("listaOrganizador", organizadores);
		model.addAttribute("listaEstados", EstadoEvento.values());
		return "evento/formEvento";
	}

	@GetMapping("/detalle/{id}")
	public String detalleEvento(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Evento evento = eventoService.buscarPorId(id);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			return eventoAjeno(attributes);
		}
		boolean abierto = evento.getEstado() != EstadoEvento.CANCELADO && evento.getEstado() != EstadoEvento.FINALIZADO;
		model.addAttribute("evento", evento);
		model.addAttribute("horario", horarioService.vigente(id).orElse(null));
		model.addAttribute("totalDias", DiasEvento.dias(evento).size());
		model.addAttribute("diasRequeridos", DiasEvento.diasRequeridos(evento));
		model.addAttribute("inscritos", inscripcionRepository.countByEventoIdAndEstado(id, EstadoInscripcion.INSCRITO));
		model.addAttribute("enEspera", inscripcionRepository.countByEventoIdAndEstado(id, EstadoInscripcion.EN_LISTA_ESPERA));
		model.addAttribute("solicitudes", inscripcionRepository.countByEventoIdAndEstado(id, EstadoInscripcion.SOLICITADA));
		model.addAttribute("constancias", constanciaRepository.findByEventoId(id).size());
		model.addAttribute("aceptaInscripciones", abierto && evento.tieneHorario() && !evento.yaEmpezo());
		model.addAttribute("abierto", abierto);
		return "evento/detalleEvento";
	}

	@PostMapping("/eliminar/{id}")
	public String eliminarEvento(@PathVariable Integer id, RedirectAttributes attributes) {
		Evento evento = eventoService.buscarPorId(id);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			return eventoAjeno(attributes);
		}
		try {
			gestionEventoService.eliminar(evento);
			attributes.addFlashAttribute("msg", "Evento eliminado correctamente");
		} catch (DatosInvalidos e) {
			attributes.addFlashAttribute("msg", e.getMessage());
		} catch (DataIntegrityViolationException e) {
			attributes.addFlashAttribute("msg", "No se puede eliminar: el evento tiene historial. Mejor cancelalo");
		}
		return "redirect:/evento/listarevento";
	}

	// El organizador solo ve sus eventos; el administrador, todos
	private static List<Evento> soloGestionables(List<Evento> eventos) {
		return eventos.stream().filter(Sesion::puedeGestionar).toList();
	}

	private static String eventoAjeno(RedirectAttributes attributes) {
		attributes.addFlashAttribute("msg", Sesion.MSG_EVENTO_AJENO);
		return "redirect:/evento/listarevento";
	}
}
