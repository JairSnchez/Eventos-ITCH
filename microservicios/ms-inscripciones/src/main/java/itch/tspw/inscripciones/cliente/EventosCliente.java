package itch.tspw.inscripciones.cliente;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Llamada REST a ms-eventos, localizado por su nombre en Eureka. */
@Configuration
public class EventosCliente {

    @Bean
    ConsultaEventos consultaEventos(LoadBalancerClient balanceador) {
        return id -> {
            ServiceInstance instancia = balanceador.choose("ms-eventos");
            if (instancia == null) {
                throw noDisponible();
            }
            try {
                return RestClient.create(instancia.getUri().toString())
                        .get().uri("/api/eventos/{id}", id).retrieve().body(EventoRemoto.class);
            } catch (HttpClientErrorException.NotFound e) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el evento " + id);
            } catch (RestClientException e) {
                throw noDisponible();
            }
        };
    }

    private static ResponseStatusException noDisponible() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de eventos no está disponible");
    }
}
