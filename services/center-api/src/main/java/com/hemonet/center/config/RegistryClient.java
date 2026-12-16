package com.hemonet.center.config;

import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Registry del ESB: el banco de sangre se da de alta en Node-RED al arrancar y vuelve a avisar cada 30 s
 * (latido). Así Node-RED sabe qué centros hay y en qué URL están (discovery) sin tenerlos escritos a mano,
 * y si Node-RED se reinicia, en menos de 30 s vuelve a conocerlos a todos.
 * <p>
 * Si {@code hemonet.registry.url} está vacío (por ejemplo en los tests o sin Docker) no hace nada.
 */
@Component
public class RegistryClient {

    private static final Logger log = LoggerFactory.getLogger(RegistryClient.class);

    private final RestClient http;
    private final CenterProperties center;
    private final String registryUrl;
    private final String publicUrl;
    private boolean registered;

    @Autowired
    public RegistryClient(CenterProperties center,
            @Value("${hemonet.registry.url:}") String registryUrl,
            @Value("${hemonet.center.url:}") String publicUrl) {
        this(RestClient.builder().requestFactory(timeouts()), center, registryUrl, publicUrl);
    }

    /** Constructor para los tests: permite simular Node-RED con MockRestServiceServer. */
    RegistryClient(RestClient.Builder builder, CenterProperties center, String registryUrl, String publicUrl) {
        this.http = builder.build();
        this.center = center;
        this.registryUrl = registryUrl;
        this.publicUrl = publicUrl;
    }

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        return factory;
    }

    @Scheduled(initialDelay = 3_000, fixedDelay = 30_000)
    public void heartbeat() {
        register();
    }

    /** Envía el alta (o el latido). Devuelve true si Node-RED la ha aceptado. */
    boolean register() {
        if (registryUrl == null || registryUrl.isBlank()) {
            return false;
        }
        Map<String, String> body = Map.of(
                "id", center.id(),
                "name", center.name(),
                "province", center.province(),
                "url", publicUrl);
        try {
            http.post()
                    .uri(registryUrl + "/registry")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            if (!registered) {
                log.info("Registrado en Node-RED ({}) como '{}' en {}", registryUrl, center.id(), publicUrl);
            }
            registered = true;
        } catch (RestClientException e) {
            // Node-RED puede arrancar después que la API: se reintenta en el siguiente latido
            if (registered) {
                log.warn("Node-RED ({}) no responde: {}", registryUrl, e.getMessage());
            } else {
                log.debug("Todavía no se ha podido registrar en Node-RED: {}", e.getMessage());
            }
            registered = false;
        }
        return registered;
    }
}
