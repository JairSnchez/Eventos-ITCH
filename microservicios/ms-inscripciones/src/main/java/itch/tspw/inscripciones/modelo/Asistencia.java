package itch.tspw.inscripciones.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.*;

@Entity
@Table(name = "asistencia")
public class Asistencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;
    @ManyToOne
    @JoinColumn(name = "idInscripcion")
    public Inscripcion inscripcion;
    public LocalDate fecha;
    public LocalTime hora;
}
