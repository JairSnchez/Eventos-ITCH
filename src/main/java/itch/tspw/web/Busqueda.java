package itch.tspw.web;

import java.text.Normalizer;
import java.util.Locale;

// Utilidades para la barra de busqueda rapida de las pantallas de listado.
// Texto: coincide si el dato CONTIENE lo escrito, sin importar mayusculas ni acentos.
// ID: coincide solo si es exactamente ese numero (buscar 1 no devuelve el 10 ni el 11).
public final class Busqueda {

	private Busqueda() {
	}

	// Devuelve el texto buscado limpio, o null si viene vacio (en ese caso no se filtra)
	public static String limpiar(String q) {
		return (q == null || q.isBlank()) ? null : q.trim();
	}

	// True si alguno de los valores contiene el texto buscado. Si no hay texto, todo coincide.
	public static boolean coincideTexto(String q, Object... valores) {
		if (q == null) {
			return true;
		}
		String buscado = normalizar(q);
		for (Object valor : valores) {
			if (valor != null && normalizar(valor.toString()).contains(buscado)) {
				return true;
			}
		}
		return false;
	}

	// True si el ID es exactamente el texto buscado. Si no hay texto, todo coincide.
	public static boolean coincideId(String q, Integer id) {
		return q == null || (id != null && id.toString().equals(q));
	}

	private static String normalizar(String texto) {
		return Normalizer.normalize(texto, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT);
	}
}
