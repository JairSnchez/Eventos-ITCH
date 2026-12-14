package itch.tspw.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import com.lowagie.text.DocumentException;

import itch.tspw.model.Reporte;
import itch.tspw.model.RolUsuario;
import itch.tspw.model.TipoReporte;
import itch.tspw.model.Usuario;
import itch.tspw.repository.CategoriaRepository;
import itch.tspw.repository.UsuarioRepository;
import itch.tspw.service.IReporteService;
import itch.tspw.web.Busqueda;
import itch.tspw.web.PdfReporte;
import itch.tspw.web.Sesion;

// Reportes: consulta con filtros, guardar una copia fija, ver y PDF.
// El administrador ve todos; el organizador solo sus eventos y sus reportes.
@Controller
@RequestMapping("/reporte")
public class ReporteWebController {

	// Filtros de la pantalla; sin fechas se usa el mes actual
	public record Filtros(TipoReporte tipo, LocalDate desde, LocalDate hasta, String evento, String categoria,
						  String organizador) {
		static Filtros de(TipoReporte tipo, LocalDate desde, LocalDate hasta, String evento, String categoria,
						  String organizador) {
			LocalDate hoy = LocalDate.now();
			return new Filtros(tipo != null ? tipo : TipoReporte.ASISTENCIA_POR_EVENTO,
					desde != null ? desde : hoy.withDayOfMonth(1),
					hasta != null ? hasta : hoy.withDayOfMonth(hoy.lengthOfMonth()),
					evento, categoria, organizador);
		}

		String consulta() {
			return UriComponentsBuilder.newInstance()
					.queryParam("tipo", tipo.name()).queryParam("desde", desde).queryParam("hasta", hasta)
					.queryParam("evento", "{e}").queryParam("categoria", "{c}").queryParam("organizador", "{o}")
					.encode()
					.buildAndExpand(evento == null ? "" : evento, categoria == null ? "" : categoria,
							organizador == null ? "" : organizador)
					.toUriString();
		}
	}

	@Autowired
	private IReporteService reporteService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	private Usuario yo() {
		return usuarioRepository.findById(Sesion.idActual()).orElseThrow();
	}

	@GetMapping("/vista-previa")
	public String vistaPrevia(@RequestParam(required = false) TipoReporte tipo,
							  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
							  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
							  @RequestParam(required = false) String evento,
							  @RequestParam(required = false) String categoria,
							  @RequestParam(required = false) String organizador,
							  Model model) {
		Filtros f = Filtros.de(tipo, desde, hasta, evento, categoria, organizador);
		model.addAttribute("f", f);
		model.addAttribute("tipos", TipoReporte.values());
		model.addAttribute("categorias", categoriaRepository.findAll());
		model.addAttribute("organizadores", Sesion.esAdmin()
				? usuarioRepository.findByRol(RolUsuario.ORGANIZADOR) : List.of());
		try {
			model.addAttribute("reporte", calcular(f));
			model.addAttribute("consulta", f.consulta());
		} catch (IllegalArgumentException e) {
			model.addAttribute("error", e.getMessage());
		}
		return "reporte/vistaPrevia";
	}

	@PostMapping("/generar")
	public String generar(@RequestParam TipoReporte tipo,
						  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
						  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
						  @RequestParam(required = false) String evento,
						  @RequestParam(required = false) String categoria,
						  @RequestParam(required = false) String organizador,
						  RedirectAttributes attributes) {
		try {
			Reporte r = reporteService.generar(tipo, desde, hasta, evento, categoria, organizador, yo());
			attributes.addFlashAttribute("msg", "Reporte guardado: " + r.getTipoReporte().getEtiqueta() + ".");
			return "redirect:/reporte/ver/" + r.getId();
		} catch (IllegalArgumentException e) {
			attributes.addFlashAttribute("error", e.getMessage());
			return "redirect:/reporte/vista-previa";
		}
	}

	@GetMapping("/listar")
	public String listar(@RequestParam(value = "q", required = false) String q, Model model) {
		String buscado = Busqueda.limpiar(q);
		model.addAttribute("historial", reporteService.buscarReportesDe(yo()).stream()
				.filter(r -> Busqueda.coincideId(buscado, r.getId())
						|| Busqueda.coincideTexto(buscado, r.getTipoReporte().getEtiqueta(),
								r.getUsuario() != null ? r.getUsuario().getNombreCompleto() : null))
				.toList());
		model.addAttribute("q", q);
		return "reporte/listaReporte";
	}

	@GetMapping("/ver/{id}")
	public String ver(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Reporte r = reporteService.buscarPorId(id);
		if (r == null || !puedeVer(r)) {
			attributes.addFlashAttribute("error", "No puedes ver este reporte");
			return "redirect:/reporte/listar";
		}
		model.addAttribute("reporte", r);
		return "reporte/verReporte";
	}

	// Vista previa del PDF (de un reporte guardado o de la consulta actual)
	@GetMapping("/vista-pdf")
	public String vistaPdf(@RequestParam(required = false) Integer id,
						   @RequestParam(required = false) TipoReporte tipo,
						   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
						   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
						   @RequestParam(required = false) String evento,
						   @RequestParam(required = false) String categoria,
						   @RequestParam(required = false) String organizador,
						   Model model) {
		String consulta = Filtros.de(tipo, desde, hasta, evento, categoria, organizador).consulta();
		model.addAttribute("urlPdf", id != null ? "/reporte/pdf/" + id : "/reporte/pdf-previa" + consulta);
		model.addAttribute("urlDescargar", id != null ? "/reporte/pdf/" + id + "?adjunto=true"
				: "/reporte/pdf-previa" + consulta + "&adjunto=true");
		model.addAttribute("urlRegresar", id != null ? "/reporte/ver/" + id : "/reporte/vista-previa" + consulta);
		return "reporte/vistaPdf";
	}

	@GetMapping("/pdf-previa")
	public ResponseEntity<byte[]> pdfPrevia(@RequestParam(required = false) TipoReporte tipo,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@RequestParam(required = false) String evento,
			@RequestParam(required = false) String categoria,
			@RequestParam(required = false) String organizador,
			@RequestParam(defaultValue = "false") boolean adjunto) throws DocumentException {
		try {
			return enviarPdf(calcular(Filtros.de(tipo, desde, hasta, evento, categoria, organizador)),
					"reporte.pdf", adjunto);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().build();
		}
	}

	@GetMapping("/pdf/{id}")
	public ResponseEntity<byte[]> pdf(@PathVariable Integer id,
			@RequestParam(defaultValue = "false") boolean adjunto) throws DocumentException {
		Reporte r = reporteService.buscarPorId(id);
		if (r == null || !puedeVer(r)) {
			return ResponseEntity.notFound().build();
		}
		return enviarPdf(r, "reporte-" + id + ".pdf", adjunto);
	}

	private Reporte calcular(Filtros f) {
		return reporteService.previsualizar(f.tipo(), f.desde(), f.hasta(), f.evento(), f.categoria(),
				f.organizador(), yo());
	}

	private ResponseEntity<byte[]> enviarPdf(Reporte r, String nombre, boolean adjunto) throws DocumentException {
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						(adjunto ? "attachment" : "inline") + "; filename=\"" + nombre + "\"")
				.body(PdfReporte.generar(r));
	}

	private boolean puedeVer(Reporte r) {
		return Sesion.esAdmin() || (r.getUsuario() != null && r.getUsuario().getId().equals(Sesion.idActual()));
	}
}
