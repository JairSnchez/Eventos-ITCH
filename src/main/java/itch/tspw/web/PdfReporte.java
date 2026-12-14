package itch.tspw.web;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import itch.tspw.model.Reporte;
import itch.tspw.model.ReporteDetalle;
import itch.tspw.model.TipoReporte;

// Reporte en PDF (OpenPDF): logos, titulo, filtros, autor, totales, tabla y grafica de barras
public final class PdfReporte {

	private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final Color AZUL = new Color(0x03, 0x6d, 0xda);
	private static final Color NARANJA = new Color(0xeb, 0x68, 0x34);

	private PdfReporte() {
	}

	public static byte[] generar(Reporte r) throws DocumentException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		Document doc = new Document(PageSize.LETTER.rotate(), 36, 36, 30, 36);
		PdfWriter.getInstance(doc, out);
		doc.open();

		PdfPTable encabezado = new PdfPTable(new float[] { 1.3f, 6f, 1.3f });
		encabezado.setWidthPercentage(100);
		encabezado.addCell(logo(Logos.tecnm()));
		PdfPCell centro = sinBorde(new Phrase("TECNOLÓGICO NACIONAL DE MÉXICO\n" + Logos.INSTITUTO,
				FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13)));
		centro.setHorizontalAlignment(Element.ALIGN_CENTER);
		centro.setLeading(18, 0);
		encabezado.addCell(centro);
		encabezado.addCell(logo(Logos.instituto()));
		doc.add(encabezado);

		Paragraph titulo = new Paragraph("REPORTE: " + r.getTipoReporte().getEtiqueta().toUpperCase(),
				FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15));
		titulo.setAlignment(Element.ALIGN_CENTER);
		titulo.setSpacingBefore(8);
		titulo.setSpacingAfter(8);
		doc.add(titulo);
		Font chica = FontFactory.getFont(FontFactory.HELVETICA, 10);
		doc.add(new Paragraph("Filtros: " + r.getParametrosFiltro(), chica));
		doc.add(new Paragraph("Autor: " + r.getUsuario().getNombreCompleto() + "    Generado: "
				+ r.getFechaGeneracion().format(FORMATO), chica));
		doc.add(new Paragraph("Personas distintas: " + r.getPersonasDistintas() + "    Asistencias: "
				+ r.getTotalAsistencias() + "    Inscritos: " + r.getTotalInscritos() + "    Constancias: "
				+ r.getTotalConstancias(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11)));
		doc.add(tabla(r));
		if (r.getDetalles().isEmpty()) {
			doc.add(new Paragraph("No hay datos para este periodo.", chica));
		} else {
			grafica(doc, r);
		}
		doc.close();
		return out.toByteArray();
	}

	private static PdfPTable tabla(Reporte r) {
		boolean eventos = r.getTipoReporte() == TipoReporte.PARTICIPACION_POR_CATEGORIA
				|| r.getTipoReporte() == TipoReporte.EVENTOS_POR_ESTADO;
		boolean descripcion = r.getTipoReporte() == TipoReporte.ASISTENCIA_POR_EVENTO;
		int columnas = 5 + (eventos ? 1 : 0) + (descripcion ? 1 : 0);
		PdfPTable tabla = new PdfPTable(columnas);
		tabla.setWidthPercentage(100);
		tabla.setSpacingBefore(10);
		tabla.setHeaderRows(1);
		tabla.addCell(celda("Nombre", true));
		if (descripcion) {
			tabla.addCell(celda("Fechas y organizador", true));
		}
		if (eventos) {
			tabla.addCell(celda("Eventos", true));
		}
		for (String h : new String[] { "Inscritos", "Personas que asistieron", "Asistencias registradas", "Constancias" }) {
			tabla.addCell(celda(h, true));
		}
		for (ReporteDetalle d : r.getDetalles()) {
			tabla.addCell(celda(d.getNombre(), false));
			if (descripcion) {
				tabla.addCell(celda(d.getDescripcion(), false));
			}
			if (eventos) {
				tabla.addCell(celda(String.valueOf(d.getEventos()), false));
			}
			for (int n : new int[] { d.getInscritos(), d.getPersonas(), d.getAsistencias(), d.getConstancias() }) {
				tabla.addCell(celda(String.valueOf(n), false));
			}
		}
		tabla.addCell(celda("TOTAL", true));
		if (descripcion) {
			tabla.addCell(celda("", true));
		}
		if (eventos) {
			tabla.addCell(celda(String.valueOf(r.getTotalEventos()), true));
		}
		for (int n : new int[] { r.getTotalInscritos(), r.getTotalPersonas(), r.getTotalAsistencias(),
				r.getTotalConstancias() }) {
			tabla.addCell(celda(String.valueOf(n), true));
		}
		return tabla;
	}

	private static void grafica(Document doc, Reporte r) throws DocumentException {
		boolean porEstado = r.getTipoReporte() == TipoReporte.EVENTOS_POR_ESTADO;
		Paragraph titulo = new Paragraph(porEstado ? "Numero de eventos" : "Personas (azul) y asistencias (naranja)",
				FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11));
		titulo.setSpacingBefore(14);
		titulo.setSpacingAfter(4);
		doc.add(titulo);
		PdfPTable grafica = new PdfPTable(new float[] { 3f, 8f });
		grafica.setWidthPercentage(100);
		for (ReporteDetalle d : r.getDetalles()) {
			grafica.addCell(sinBorde(new Phrase(d.getNombre(), FontFactory.getFont(FontFactory.HELVETICA, 9))));
			PdfPTable barras = new PdfPTable(1);
			barras.setWidthPercentage(100);
			if (porEstado) {
				barras.addCell(barra(d.getEventos(), r.getMaximoGrafica(), AZUL));
			} else {
				barras.addCell(barra(d.getPersonas(), r.getMaximoGrafica(), AZUL));
				barras.addCell(barra(d.getAsistencias(), r.getMaximoGrafica(), NARANJA));
			}
			PdfPCell contenedor = new PdfPCell(barras);
			contenedor.setBorder(Rectangle.NO_BORDER);
			contenedor.setPaddingBottom(7);
			grafica.addCell(contenedor);
		}
		doc.add(grafica);
	}

	// Una barra proporcional con su valor al final
	private static PdfPCell barra(int valor, int maximo, Color color) {
		float largo = Math.max(0.2f, 90f * valor / maximo);
		PdfPTable fila = new PdfPTable(new float[] { largo, 100f - largo });
		fila.setWidthPercentage(100);
		PdfPCell lleno = new PdfPCell(new Phrase(" ", FontFactory.getFont(FontFactory.HELVETICA, 5)));
		lleno.setBorder(Rectangle.NO_BORDER);
		if (valor > 0) {
			lleno.setBackgroundColor(color);
		}
		fila.addCell(lleno);
		fila.addCell(sinBorde(new Phrase(String.valueOf(valor), FontFactory.getFont(FontFactory.HELVETICA, 8))));
		PdfPCell c = new PdfPCell(fila);
		c.setBorder(Rectangle.NO_BORDER);
		c.setPaddingBottom(1);
		return c;
	}

	private static PdfPCell logo(Image imagen) {
		imagen.scaleToFit(90, 55);
		PdfPCell c = new PdfPCell(imagen, false);
		c.setBorder(Rectangle.NO_BORDER);
		c.setHorizontalAlignment(Element.ALIGN_CENTER);
		return c;
	}

	private static PdfPCell sinBorde(Phrase texto) {
		PdfPCell c = new PdfPCell(texto);
		c.setBorder(Rectangle.NO_BORDER);
		return c;
	}

	private static PdfPCell celda(String texto, boolean negrita) {
		PdfPCell c = new PdfPCell(new Paragraph(texto == null ? "" : texto,
				FontFactory.getFont(negrita ? FontFactory.HELVETICA_BOLD : FontFactory.HELVETICA, 9)));
		c.setPadding(4);
		return c;
	}
}
