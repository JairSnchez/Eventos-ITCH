package itch.tspw.inscripciones.modelo;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "constancia")
public class Constancia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;
    @OneToOne
    @JoinColumn(name = "idInscripcion")
    public Inscripcion inscripcion;
    public String folio;
    public String tituloEvento;
    public LocalDateTime emitida;
}
