package itch.tspw.usuarios.modelo;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Integer id;
    public String nombre;
    public String correo;
    public String username;
    public String password;
    @Enumerated(EnumType.STRING)
    public Rol rol;
    public boolean activo = true;
    public LocalDateTime creado = LocalDateTime.now();
}
