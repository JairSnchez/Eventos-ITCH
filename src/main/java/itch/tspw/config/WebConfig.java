package itch.tspw.config;

import java.time.format.DateTimeFormatter;
import java.io.File;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.format.datetime.standard.DateTimeFormatterRegistrar;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Value("${app.upload.imagenes:/data/uploads/imagenes}")
	private String carpetaImagenes;

	@Autowired
	private CambioPasswordInterceptor cambioPasswordInterceptor;

	@Autowired
	private UltimoAccesoInterceptor ultimoAccesoInterceptor;

	// Las horas se escriben en formato de 24 horas (tambien en los campos de los formularios)
	@Override
	public void addFormatters(FormatterRegistry registry) {
		DateTimeFormatterRegistrar horas = new DateTimeFormatterRegistrar();
		horas.setTimeFormatter(DateTimeFormatter.ofPattern("HH:mm"));
		horas.registerFormatters(registry);
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(ultimoAccesoInterceptor).excludePathPatterns("/assets/**", "/imagenes/**", "/error");
		// Obliga a cambiar la contrasena temporal antes de usar el sistema
		registry.addInterceptor(cambioPasswordInterceptor)
				.excludePathPatterns("/cambiar-password", "/login", "/logout", "/assets/**", "/imagenes/**",
						"/constancias/**", "/error");
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {

		// Las constancias PDF ya no se sirven como archivos estaticos: se descargan por
		// /constancia/descargar/{id}, que revisa quien puede verlas (ver ConstanciaWebController).

		// Convertimos la ruta configurada en una ruta absoluta en disco,
		// para que no importe desde donde se este ejecutando la aplicacion.
		String rutaAbsoluta = new File(carpetaImagenes).getAbsolutePath();

		// Primero busca las imagenes que ya vienen con el proyecto
		// (src/main/resources/static/imagenes) y, si no la encuentra ahi,
		// busca en la carpeta externa donde se guardan las imagenes que
		// suben los usuarios desde el formulario de Evento.
		registry.addResourceHandler("/imagenes/**")
				.addResourceLocations("classpath:/static/imagenes/", "file:" + rutaAbsoluta + File.separator);
	}
}
