package itch.tspw.web;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

// Imagenes subidas por los usuarios: nombre unico en la carpeta externa y borrado de la anterior.
@Component
public class Archivos {

	public static final String SIN_IMAGEN = "noImagen.jpg";

	private static final Set<String> EXTENSIONES = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");

	@Value("${app.upload.imagenes:/data/uploads/imagenes}")
	private String carpeta;

	public static boolean hayArchivo(MultipartFile archivo) {
		return archivo != null && !archivo.isEmpty();
	}

	public static boolean esImagen(MultipartFile archivo) {
		return archivo.getContentType() != null && archivo.getContentType().startsWith("image/")
				&& EXTENSIONES.contains(extension(archivo));
	}

	public String guardarImagen(MultipartFile archivo) {
		String nombre = UUID.randomUUID() + extension(archivo);
		try {
			Path dir = Paths.get(carpeta);
			Files.createDirectories(dir);
			Files.write(dir.resolve(nombre), archivo.getBytes());
		} catch (IOException e) {
			throw new IllegalStateException("No se pudo guardar la imagen", e);
		}
		return nombre;
	}

	public void borrar(String nombre) {
		if (nombre == null || nombre.isBlank() || nombre.equals(SIN_IMAGEN)) {
			return;
		}
		try {
			Files.deleteIfExists(Paths.get(carpeta).resolve(Paths.get(nombre).getFileName()));
		} catch (IOException e) {
			// La imagen huerfana no afecta al sistema
		}
	}

	private static String extension(MultipartFile archivo) {
		String original = archivo.getOriginalFilename();
		int punto = original == null ? -1 : original.lastIndexOf('.');
		return punto < 0 ? "" : original.substring(punto).toLowerCase(Locale.ROOT);
	}
}
