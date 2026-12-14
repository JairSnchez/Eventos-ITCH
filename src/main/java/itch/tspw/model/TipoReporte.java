package itch.tspw.model;

// Los 4 reportes del modulo de Reportes (mismos que el proyecto de referencia jair.zip)
public enum TipoReporte {
	ASISTENCIA_POR_EVENTO("Asistencia por evento"),
	PARTICIPACION_POR_CATEGORIA("Participacion por categoria"),
	EVENTOS_POR_ESTADO("Eventos por estado"),
	PARTICIPACION_POR_TIPO_USUARIO("Participacion por tipo de usuario");

	private final String etiqueta;

	TipoReporte(String etiqueta) {
		this.etiqueta = etiqueta;
	}

	public String getEtiqueta() {
		return etiqueta;
	}
}
