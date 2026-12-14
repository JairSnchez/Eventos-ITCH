package itch.tspw.web;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.core.io.ClassPathResource;

import com.lowagie.text.BadElementException;
import com.lowagie.text.Image;

// Logos del TecNM y del instituto para los PDF
public final class Logos {

	public static final String INSTITUTO = "Instituto Tecnológico de Chilpancingo";

	private Logos() {
	}

	public static Image tecnm() {
		return cargar("logos/tecnm.png");
	}

	public static Image instituto() {
		return cargar("logos/instituto.jpg");
	}

	private static Image cargar(String ruta) {
		try (InputStream in = new ClassPathResource(ruta).getInputStream()) {
			return Image.getInstance(in.readAllBytes());
		} catch (IOException | BadElementException e) {
			throw new IllegalStateException("No se pudo cargar el logo " + ruta, e);
		}
	}
}
