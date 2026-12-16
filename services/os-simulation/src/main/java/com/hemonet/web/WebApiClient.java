package com.hemonet.web;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.hemonet.BloodComponent;
import com.hemonet.BloodGroup;

/**
 * Habla con las APIs de los bancos de sangre de la web (una por provincia).
 * La base de datos de la web es la que manda: la simulación no guarda stock propio,
 * solo pide, consulta y cambia estados a través de estas llamadas.
 * Usa el HttpClient de Java; el JSON se escribe y se lee a mano para no añadir librerías.
 */
public class WebApiClient {

    /** Respuesta de PUT /requests/{id}/status. */
    public enum StatusResult { OK, CONFLICT }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final SimulationConfig config;

    public WebApiClient(SimulationConfig config) {
        this.config = config;
    }

    /** POST /requests. Devuelve el id que asigna la web. */
    public long createRequest(String provinceId, String hospital, BloodGroup group, BloodComponent component,
                              int quantity, boolean urgent) throws IOException, InterruptedException {
        String body = "{\"hospital\":\"" + escape(hospital) + "\",\"bloodGroup\":\"" + group
                + "\",\"component\":\"" + component + "\",\"quantity\":" + quantity + ",\"urgent\":" + urgent + "}";
        HttpResponse<String> res = send(provinceId, "/requests", "POST", body);
        if (res.statusCode() != 201) {
            throw new IOException("POST /requests devolvió " + res.statusCode() + ": " + res.body());
        }
        Matcher m = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(res.body());
        if (!m.find()) {
            throw new IOException("Respuesta sin id: " + res.body());
        }
        return Long.parseLong(m.group(1));
    }

    /** GET /coverage: unidades disponibles de un grupo y componente en la provincia. */
    public int availableUnits(String provinceId, BloodGroup group, BloodComponent component)
            throws IOException, InterruptedException {
        HttpResponse<String> res = send(provinceId, "/coverage", "GET", null);
        if (res.statusCode() != 200) {
            throw new IOException("GET /coverage devolvió " + res.statusCode());
        }
        Pattern item = Pattern.compile("\\{\"bloodGroup\":\"" + group + "\",\"component\":\"" + component
                + "\",\"available\":(\\d+)");
        Matcher m = item.matcher(res.body());
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** PUT /requests/{id}/status con ASSIGNED (aceptar) o DELIVERED (entregada). */
    public StatusResult changeStatus(String provinceId, long requestId, String status)
            throws IOException, InterruptedException {
        HttpResponse<String> res = send(provinceId, "/requests/" + requestId + "/status", "PUT",
                "{\"status\":\"" + status + "\"}");
        if (res.statusCode() == 200) {
            return StatusResult.OK;
        }
        if (res.statusCode() == 409) {
            return StatusResult.CONFLICT;   // la atendió antes una persona, o la última bolsa se la ha llevado otra solicitud
        }
        throw new IOException("PUT status devolvió " + res.statusCode() + ": " + res.body());
    }

    private HttpResponse<String> send(String provinceId, String path, String method, String body)
            throws IOException, InterruptedException {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(config.bankUrl(provinceId) + path))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json");
        if (body == null) {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
