package itch.tspw.inscripciones.modelo;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "inscripcion")
public class Inscripcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;
    /** Ids de otras bases: evento (ms-eventos) y usuario (ms-usuarios). */
    public Integer idEvento;
    public Integer idUsuario;
    public String nombreUsuario;
    @Enumerated(EnumType.STRING)
    public EstadoInscripcion estado;
    public String codigo;
    public LocalDateTime fecha;
}
