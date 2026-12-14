package itch.tspw.usuarios.error;

/** Cuerpo JSON de todas las respuestas de error. */
public record ErrorApi(int status, String error, String mensaje) {
}
