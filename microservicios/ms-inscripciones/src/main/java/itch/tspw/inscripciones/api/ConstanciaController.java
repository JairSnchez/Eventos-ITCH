package itch.tspw.inscripciones.api;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;

import itch.tspw.inscripciones.error.Errores;
import itch.tspw.inscripciones.modelo.Constancia;
import itch.tspw.inscripciones.repositorio.ConstanciaRepository;
import itch.tspw.inscripciones.servicio.InscripcionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/constancias")
public class ConstanciaController {

    public record Solicitud(@NotNull Integer idInscripcion) {
    }

    private final InscripcionService servicio;
    private final ConstanciaRepository constancias;

    public ConstanciaController(InscripcionService servicio, ConstanciaRepository constancias) {
        this.servicio = servicio;
        this.constancias = constancias;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Constancia emitir(@Valid @RequestBody Solicitud datos, @AuthenticationPrincipal Jwt jwt) {
        return servicio.emitirConstancia(datos.idInscripcion(), jwt);
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public byte[] pdf(@PathVariable Integer id, @AuthenticationPrincipal Jwt jwt) {
        Constancia c = constancias.findById(id)
                .orElseThrow(() -> Errores.noEncontrado("No existe la constancia " + id));
        servicio.propia(c.inscripcion.id, jwt);
        var salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.LETTER.rotate(), 70, 70, 100, 70);
        PdfWriter.getInstance(documento, salida);
        documento.open();
        agregar(documento, "CONSTANCIA DE PARTICIPACIÓN", 26, Font.BOLD);
        agregar(documento, "Se otorga a", 14, Font.NORMAL);
        agregar(documento, c.inscripcion.nombreUsuario, 22, Font.BOLD);
        agregar(documento, "por su asistencia al evento", 14, Font.NORMAL);
        agregar(documento, c.tituloEvento, 18, Font.BOLD);
        agregar(documento, "Folio " + c.folio + "   ·   "
                + c.emitida.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")), 10, Font.NORMAL);
        documento.close();
        return salida.toByteArray();
    }

    private static void agregar(Document documento, String texto, int tamano, int estilo) {
        Paragraph p = new Paragraph(texto, new Font(Font.HELVETICA, tamano, estilo));
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(18);
        documento.add(p);
    }
}
