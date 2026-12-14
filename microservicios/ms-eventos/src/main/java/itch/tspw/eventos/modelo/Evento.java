package itch.tspw.eventos.modelo;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.persistence.*;

@Entity
@Table(name = "evento")
public class Evento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;
    public String titulo;
    public String descripcion;
    @ManyToOne
    @JoinColumn(name = "idCategoria")
    public Categoria categoria;
    @ManyToOne
    @JoinColumn(name = "idEspacio")
    public Espacio espacio;
    /** Id del usuario en ms-usuarios (no hay llave foránea entre bases distintas). */
    public Integer idOrganizador;
    public LocalDate fechaInicio;
    public LocalDate fechaFin;
    public LocalTime horaInicio;
    public LocalTime horaFin;
    public Integer cupo;
    @Enumerated(EnumType.STRING)
    public EstadoEvento estado = EstadoEvento.PROGRAMADO;
}
