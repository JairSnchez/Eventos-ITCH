package itch.tspw.controller;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;


import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.MetodoValidacion;
import itch.tspw.repository.EstudianteRepository;
import itch.tspw.repository.EventoRepository;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.model.EstadoEvento;
import itch.tspw.web.CodigoEventoDia;
import itch.tspw.web.ImagenQR;
import itch.tspw.web.DiasEvento;
import itch.tspw.web.Sesion;

// QR del evento (como en el proyecto de referencia): el organizador lo proyecta y cada participante
// lo escanea con su celular para registrar su entrada del dia.
@Controller
public class QrEventoController {

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private EstudianteRepository estudianteRepository;

	@Autowired
	private InscripcionRepository inscripcionRepository;

	@Autowired
	private IAsistenciaService asistenciaService;

	@Autowired
	private CodigoEventoDia codigoEventoDia;

	@Value("${app.base-url:http://localhost:8080}")
	private String baseUrl;

	// Solo el personal (y el organizador del evento): muestra el QR de hoy
	@GetMapping("/qr/evento/{id}")
	public String qrEvento(@PathVariable Integer id, Model model, RedirectAttributes attributes) {
		Evento evento = eventoRepository.findById(id).orElse(null);
		if (evento == null || !Sesion.puedeGestionar(evento)) {
			attributes.addFlashAttribute("error", Sesion.MSG_EVENTO_AJENO);
			return "redirect:/evento/listarevento";
		}
		LocalDate hoy = LocalDate.now();
		if (!DiasEvento.esDiaDelEvento(evento, hoy) || evento.getEstado() == EstadoEvento.CANCELADO
				|| evento.getEstado() == EstadoEvento.FINALIZADO) {
			attributes.addFlashAttribute("error", "Hoy no es un dia del evento: no hay QR que proyectar");
			return "redirect:/evento/detalle/" + id;
		}
		String url = baseUrl.replaceAll("/+$", "") + "/asistencia/registrarme/" + id + "/"
				+ codigoEventoDia.codigo(id, hoy);
		model.addAttribute("evento", evento);
		model.addAttribute("hoy", hoy);
		model.addAttribute("url", url);
		model.addAttribute("qrImagen", ImagenQR.dataUri(url));
		return "qr/qrEvento";
	}

	// El participante escanea el QR del evento: se registra su entrada de hoy si esta inscrito
	@GetMapping("/asistencia/registrarme/{idEvento}/{codigo}")
	public String registrarme(@PathVariable Integer idEvento, @PathVariable String codigo,
							  Model model) {
		LocalDate hoy = LocalDate.now();
		try {
			if (!codigoEventoDia.valido(idEvento, hoy, codigo)) {
				throw new IllegalStateException("Este codigo ya no es valido: escanea el QR que esta proyectado hoy");
			}
			var est = estudianteRepository.findByUsuarioId(Sesion.idActual())
					.orElseThrow(() -> new IllegalStateException("Tu cuenta no tiene registro de participante"));
			Inscripcion ins = inscripcionRepository.findFirstByEventoIdAndEstudianteIdOrderByIdDesc(idEvento, est.getId())
					.filter(i -> i.getEstado() == EstadoInscripcion.INSCRITO)
					.orElseThrow(() -> new IllegalStateException("No estas inscrito (confirmado) en este evento"));
			asistenciaService.registrar(ins.getId(), MetodoValidacion.QR);
			var evento = ins.getEvento();
			model.addAttribute("msg", "Entrada registrada en \"" + evento.getTitulo() + "\". Llevas "
					+ asistenciaService.diasAsistidos(evento, ins.getId()) + " de " + DiasEvento.dias(evento).size()
					+ " dias. Para tu constancia necesitas " + asistenciaService.minimo(evento) + ".");
		} catch (IllegalArgumentException | IllegalStateException e) {
			model.addAttribute("error", e.getMessage());
		}
		return "qr/registrado";
	}
}
