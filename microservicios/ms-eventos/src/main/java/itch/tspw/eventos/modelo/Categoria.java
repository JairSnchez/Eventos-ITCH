package itch.tspw.eventos.modelo;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "categoria")
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;
    @NotBlank
    @Size(max = 80)
    public String nombre;
    @Size(max = 255)
    public String descripcion;
}
