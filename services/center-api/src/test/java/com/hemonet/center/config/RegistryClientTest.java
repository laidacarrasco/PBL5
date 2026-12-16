package com.hemonet.center.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Alta en el registry de Node-RED, con Node-RED simulado (mock): no hace falta tenerlo arrancado. */
class RegistryClientTest {

    private static final CenterProperties ZAMORA =
            new CenterProperties("zamora", "Banco de sangre de Zamora", "Zamora", List.of());

    @Test
    void seRegistraEnNodeRedConSuIdentidadYSuUrl() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer nodeRed = MockRestServiceServer.bindTo(builder).build();
        nodeRed.expect(requestTo("http://nodered:1880/registry"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value("zamora"))
                .andExpect(jsonPath("$.province").value("Zamora"))
                .andExpect(jsonPath("$.url").value("http://bank-zamora:8080"))
                .andRespond(withStatus(HttpStatus.CREATED));

        RegistryClient client = new RegistryClient(builder, ZAMORA, "http://nodered:1880", "http://bank-zamora:8080");

        assertThat(client.register()).isTrue();
        nodeRed.verify();
    }

    @Test
    void siNodeRedFallaNoLanzaErrorYLoReintentaraEnElSiguienteLatido() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer nodeRed = MockRestServiceServer.bindTo(builder).build();
        nodeRed.expect(requestTo("http://nodered:1880/registry")).andRespond(withServerError());

        RegistryClient client = new RegistryClient(builder, ZAMORA, "http://nodered:1880", "http://bank-zamora:8080");

        assertThat(client.register()).isFalse();
        nodeRed.verify();
    }

    @Test
    void sinUrlDelRegistryNoHaceNada() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer nodeRed = MockRestServiceServer.bindTo(builder).build();

        RegistryClient client = new RegistryClient(builder, ZAMORA, "", "http://bank-zamora:8080");

        assertThat(client.register()).isFalse();
        nodeRed.verify(); // ninguna llamada
    }
}
