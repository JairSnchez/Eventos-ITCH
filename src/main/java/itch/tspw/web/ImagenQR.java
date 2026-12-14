package itch.tspw.web;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;

// Imagen PNG de un codigo QR, lista para usarse en el src de un <img>
public final class ImagenQR {

	private ImagenQR() {
	}

	public static String dataUri(String texto) {
		try {
			var matrix = new QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, 300, 300);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			MatrixToImageWriter.writeToStream(matrix, "PNG", out);
			return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
		} catch (WriterException | IOException e) {
			throw new IllegalStateException("No se pudo generar la imagen del codigo QR", e);
		}
	}
}
