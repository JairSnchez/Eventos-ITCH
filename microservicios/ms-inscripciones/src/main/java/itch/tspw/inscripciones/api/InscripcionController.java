package itch.tspw.inscripciones.api;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;

import itch.tspw.inscripciones.modelo.Inscripcion;
import itch.tspw.inscripciones.repositorio.InscripcionRepository;
import itch.tspw.inscripciones.servicio.InscripcionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/inscripciones")
public class InscripcionController {

    public record Alta(@NotNull Integer idEvento) {
    }

    private final InscripcionService servicio;
    private final InscripcionRepository inscripciones;

    public InscripcionController(InscripcionService servicio, InscripcionRepository inscripciones) {
        this.servicio = servicio;
        this.inscripciones = inscripciones;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Inscripcion crear(@Valid @RequestBody Alta datos, @AuthenticationPrincipal Jwt jwt) {
        return servicio.inscribir(datos.idEvento(), jwt);
    }

    @GetMapping("/mias")
    public List<Inscripcion> mias(@AuthenticationPrincipal Jwt jwt) {
        return inscripciones.findByIdUsuarioOrderByFechaDesc(Integer.valueOf(jwt.getSubject()));
    }

    @GetMapping("/evento/{idEvento}")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZADOR')")
    public List<Inscripcion> delEvento(@PathVariable Integer idEvento, @AuthenticationPrincipal Jwt jwt) {
        servicio.gestionable(idEvento, jwt);
        return inscripciones.findByIdEventoOrderByFecha(idEvento);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable Integer id, @AuthenticationPrincipal Jwt jwt) {
        servicio.cancelar(id, jwt);
    }

    @GetMapping(value = "/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] qr(@PathVariable Integer id, @AuthenticationPrincipal Jwt jwt)
            throws WriterException, IOException {
        Inscripcion i = servicio.propia(id, jwt);
        var salida = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(
                new QRCodeWriter().encode(i.codigo, BarcodeFormat.QR_CODE, 260, 260), "PNG", salida);
        return salida.toByteArray();
    }
}
