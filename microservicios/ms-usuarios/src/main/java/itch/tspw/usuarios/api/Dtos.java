package itch.tspw.usuarios.api;

import itch.tspw.usuarios.modelo.Rol;
import itch.tspw.usuarios.modelo.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class Dtos {
    private Dtos() {
    }

    public record Registro(@NotBlank @Size(max = 150) String nombre,
            @NotBlank @Email @Size(max = 150) String correo,
            @NotBlank @Size(min = 4, max = 60) String username,
            @NotBlank @Size(min = 8, max = 72) String password,
            Rol rol) {
    }

    public record Login(@NotBlank String username, @NotBlank String password) {
    }

    public record Cambios(@NotBlank @Size(max = 150) String nombre,
            @NotBlank @Email @Size(max = 150) String correo,
            @NotNull Rol rol,
            @NotNull Boolean activo) {
    }

    /** Lo que se devuelve al cliente: nunca incluye la contraseña. */
    public record Vista(Integer id, String nombre, String correo, String username, Rol rol, boolean activo) {
        static Vista de(Usuario u) {
            return new Vista(u.id, u.nombre, u.correo, u.username, u.rol, u.activo);
        }
    }

    public record Token(String token, long expiraEnSegundos, Vista usuario) {
    }
}
