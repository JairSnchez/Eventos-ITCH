package itch.tspw.eventos.modelo;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "espacio")
public class Espacio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;
    @NotBlank
    @Size(max = 120)
    public String nombre;
    @NotNull
    @Min(1)
    public Integer capacidad;
    public boolean alAireLibre;
}
