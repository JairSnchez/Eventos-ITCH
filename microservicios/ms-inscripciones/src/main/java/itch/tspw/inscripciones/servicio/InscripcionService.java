package itch.tspw.inscripciones.servicio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import itch.tspw.inscripciones.cliente.ConsultaEventos;
import itch.tspw.inscripciones.cliente.EventoRemoto;
import itch.tspw.inscripciones.error.Errores;
import itch.tspw.inscripciones.modelo.*;
import itch.tspw.inscripciones.repositorio.*;

/** Reglas de negocio de inscripciones, asistencias y constancias. */
@Service
public class InscripcionService {

    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");

    private final InscripcionRepository inscripciones;
    private final AsistenciaRepository asistencias;
    private final ConstanciaRepository constancias;
    private final ConsultaEventos eventos;

    public InscripcionService(InscripcionRepository inscripciones, AsistenciaRepository asistencias,
            ConstanciaRepository constancias, ConsultaEventos eventos) {
        this.inscripciones = inscripciones;
        this.asistencias = asistencias;
        this.constancias = constancias;
        this.eventos = eventos;
    }

    /** synchronized: evita que dos peticiones simultáneas ocupen el mismo último lugar. */
    public synchronized Inscripcion inscribir(Integer idEvento, Jwt jwt) {
        EventoRemoto evento = eventos.buscar(idEvento);
        if (!"PROGRAMADO".equals(evento.estado())) {
            throw Errores.invalido("El evento está cancelado");
        }
        if (LocalDateTime.of(evento.fechaFin(), evento.horaFin()).isBefore(LocalDateTime.now(ZONA))) {
            throw Errores.invalido("El evento ya terminó");
        }
        Integer usuario = Integer.valueOf(jwt.getSubject());
        Inscripcion i = inscripciones.findByIdEventoAndIdUsuario(idEvento, usuario).orElseGet(Inscripcion::new);
        if (i.id != null && i.estado != EstadoInscripcion.CANCELADA) {
            throw Errores.invalido("Ya estás inscrito en este evento");
        }
        long ocupados = inscripciones.countByIdEventoAndEstado(idEvento, EstadoInscripcion.INSCRITO);
        i.idEvento = idEvento;
        i.idUsuario = usuario;
        i.nombreUsuario = jwt.getClaimAsString("nombre");
        i.estado = ocupados < evento.cupo() ? EstadoInscripcion.INSCRITO : EstadoInscripcion.EN_LISTA_ESPERA;
        i.codigo = UUID.randomUUID().toString();
        i.fecha = LocalDateTime.now(ZONA);
        return inscripciones.save(i);
    }

    public synchronized void cancelar(Integer id, Jwt jwt) {
        Inscripcion i = propia(id, jwt);
        if (i.estado == EstadoInscripcion.CANCELADA) {
            throw Errores.invalido("La inscripción ya estaba cancelada");
        }
        boolean liberaLugar = i.estado == EstadoInscripcion.INSCRITO;
        i.estado = EstadoInscripcion.CANCELADA;
        inscripciones.save(i);
        if (liberaLugar) {
            inscripciones.findFirstByIdEventoAndEstadoOrderByFecha(i.idEvento, EstadoInscripcion.EN_LISTA_ESPERA)
                    .ifPresent(siguiente -> {
                        siguiente.estado = EstadoInscripcion.INSCRITO;
                        inscripciones.save(siguiente);
                    });
        }
    }

    public Inscripcion propia(Integer id, Jwt jwt) {
        Inscripcion i = inscripciones.findById(id)
                .orElseThrow(() -> Errores.noEncontrado("No existe la inscripción " + id));
        if (!"ADMIN".equals(jwt.getClaimAsString("rol")) && !jwt.getSubject().equals(String.valueOf(i.idUsuario))) {
            throw Errores.prohibido("La inscripción pertenece a otra persona");
        }
        return i;
    }

    public EventoRemoto gestionable(Integer idEvento, Jwt jwt) {
        EventoRemoto evento = eventos.buscar(idEvento);
        if (!"ADMIN".equals(jwt.getClaimAsString("rol"))
                && !jwt.getSubject().equals(String.valueOf(evento.idOrganizador()))) {
            throw Errores.prohibido("No organizas este evento");
        }
        return evento;
    }

    public synchronized Asistencia registrarAsistencia(String codigo, Jwt jwt) {
        Inscripcion i = inscripciones.findByCodigo(codigo)
                .orElseThrow(() -> Errores.noEncontrado("El código no corresponde a ninguna inscripción"));
        EventoRemoto evento = gestionable(i.idEvento, jwt);
        if (i.estado != EstadoInscripcion.INSCRITO) {
            throw Errores.invalido("La inscripción no está activa: " + i.estado);
        }
        LocalDate hoy = LocalDate.now(ZONA);
        if (hoy.isBefore(evento.fechaInicio()) || hoy.isAfter(evento.fechaFin())) {
            throw Errores.invalido("La asistencia solo se registra en los días del evento");
        }
        if (asistencias.existsByInscripcionIdAndFecha(i.id, hoy)) {
            throw Errores.invalido("La asistencia de hoy ya estaba registrada");
        }
        Asistencia a = new Asistencia();
        a.inscripcion = i;
        a.fecha = hoy;
        a.hora = LocalTime.now(ZONA).truncatedTo(ChronoUnit.SECONDS);
        return asistencias.save(a);
    }

    /** Requiere asistencia en al menos el 80 % de los días del evento. */
    public synchronized Constancia emitirConstancia(Integer idInscripcion, Jwt jwt) {
        Inscripcion i = propia(idInscripcion, jwt);
        var existente = constancias.findByInscripcionId(i.id);
        if (existente.isPresent()) {
            return existente.get();
        }
        EventoRemoto evento = eventos.buscar(i.idEvento);
        long dias = ChronoUnit.DAYS.between(evento.fechaInicio(), evento.fechaFin()) + 1;
        if (i.estado != EstadoInscripcion.INSCRITO || asistencias.countByInscripcionId(i.id) * 100 < dias * 80) {
            throw Errores.invalido("Aún no cumples el 80 % de asistencia que pide la constancia");
        }
        Constancia c = new Constancia();
        c.inscripcion = i;
        c.folio = "CONST-" + evento.id() + "-" + i.id + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        c.tituloEvento = evento.titulo();
        c.emitida = LocalDateTime.now(ZONA);
        return constancias.save(c);
    }
}
