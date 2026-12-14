package itch.tspw.service.jpa;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;

import itch.tspw.model.Constancia;
import itch.tspw.model.Estudiante;
import itch.tspw.model.Evento;
import itch.tspw.model.RolUsuario;
import itch.tspw.web.Logos;

// Dibuja la constancia: carta horizontal con marco, logos, texto, firma y folio
final class PdfConstancia {

	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy",
			Locale.of("es", "MX"));
	private static final Color AZUL = new Color(0x03, 0x6d, 0xda);

	private PdfConstancia() {
	}

	static void escribir(Path archivo, Constancia c, int asistidos, int total) throws IOException {
		Evento evento = c.getEvento();
		Estudiante persona = c.getEstudiante();
		Document doc = new Document(PageSize.LETTER.rotate(), 70, 70, 50, 40);
		try (OutputStream out = Files.newOutputStream(archivo)) {
			PdfWriter writer = PdfWriter.getInstance(doc, out);
			doc.open();
			float ancho = doc.getPageSize().getWidth();
			float alto = doc.getPageSize().getHeight();
			marco(writer.getDirectContent(), ancho, alto);
			logo(doc, Logos.tecnm(), 50, alto - 50);
			Image instituto = Logos.instituto();
			instituto.scaleToFit(110, 75);
			instituto.setAbsolutePosition(ancho - 50 - instituto.getScaledWidth(), alto - 50 - instituto.getScaledHeight());
			doc.add(instituto);

			centrado(doc, "TECNOLÓGICO NACIONAL DE MÉXICO", FontFactory.HELVETICA_BOLD, 18, 0);
			centrado(doc, Logos.INSTITUTO, FontFactory.HELVETICA, 15, 4);
			centrado(doc, "otorga la presente", FontFactory.HELVETICA, 13, 28);
			Paragraph titulo = new Paragraph("CONSTANCIA", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 32, AZUL));
			titulo.setAlignment(Element.ALIGN_CENTER);
			titulo.setSpacingBefore(8);
			doc.add(titulo);
			centrado(doc, "a:", FontFactory.HELVETICA, 13, 4);
			centrado(doc, persona.getNombre(), FontFactory.HELVETICA_BOLD, 22, 10);
			boolean control = persona.getUsuario() == null || persona.getUsuario().getRol() == RolUsuario.ESTUDIANTE;
			centrado(doc, (control ? "Número de control: " : "RFC: ") + persona.getMatricula(),
					FontFactory.HELVETICA, 12, 4);
			centrado(doc, texto(evento, asistidos, total), FontFactory.HELVETICA, 13, 20);
			centrado(doc, "Chilpancingo de los Bravo, Guerrero, a " + c.getFechaEmision().format(FECHA) + ".",
					FontFactory.HELVETICA, 12, 18);
			centrado(doc, "______________________________", FontFactory.HELVETICA, 12, 36);
			centrado(doc, "Directora", FontFactory.HELVETICA_BOLD, 12, 2);
			centrado(doc, "Folio: " + c.getFolioUnico(), FontFactory.HELVETICA, 10, 14);
			doc.close();
		} catch (DocumentException e) {
			throw new IOException(e);
		}
	}

	static String texto(Evento evento, int asistidos, int total) {
		StringBuilder t = new StringBuilder("por su participación en el evento «").append(evento.getTitulo()).append("»");
		if (evento.getCategoria() != null) {
			t.append(", de la categoría ").append(evento.getCategoria().getNombre());
		}
		t.append(", realizado");
		if (evento.getEspacio() != null) {
			t.append(" en ").append(evento.getEspacio().getNombre());
		}
		LocalDate inicio = evento.getFechaInicio();
		LocalDate fin = evento.getFechaFin();
		if (inicio != null && fin != null) {
			t.append(inicio.equals(fin) ? " el " + inicio.format(FECHA)
					: " del " + inicio.format(FECHA) + " al " + fin.format(FECHA));
		}
		if (evento.getHoraInicio() != null && evento.getHoraFin() != null) {
			t.append(", de ").append(evento.getHoraInicio()).append(" a ").append(evento.getHoraFin()).append(" horas");
		}
		t.append(", con asistencia a ");
		if (total <= 1) {
			t.append("su único día");
		} else if (asistidos >= total) {
			t.append("los ").append(total).append(" días");
		} else {
			t.append(asistidos).append(" de los ").append(total).append(" días");
		}
		return t.append('.').toString();
	}

	private static void marco(PdfContentByte cb, float ancho, float alto) {
		cb.setColorStroke(AZUL);
		cb.setLineWidth(4);
		cb.rectangle(22, 22, ancho - 44, alto - 44);
		cb.stroke();
		cb.setLineWidth(1);
		cb.rectangle(30, 30, ancho - 60, alto - 60);
		cb.stroke();
	}

	private static void logo(Document doc, Image img, float x, float arriba) throws DocumentException {
		img.scaleToFit(130, 75);
		img.setAbsolutePosition(x, arriba - img.getScaledHeight());
		doc.add(img);
	}

	private static void centrado(Document doc, String texto, String fuente, int tam, float antes)
			throws DocumentException {
		Font font = FontFactory.getFont(fuente, tam);
		Paragraph p = new Paragraph(texto, font);
		p.setAlignment(Element.ALIGN_CENTER);
		p.setSpacingBefore(antes);
		doc.add(p);
	}
}
