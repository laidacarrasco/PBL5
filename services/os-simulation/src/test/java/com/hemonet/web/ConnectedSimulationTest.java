package com.hemonet.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Prueba la simulación conectada contra un banco de sangre falso (un HttpServer local que imita
 * POST /requests, GET /coverage y PUT /requests/{id}/status de la web). No hace falta la web real.
 */
class ConnectedSimulationTest {

    private HttpServer fakeBank;
    private final AtomicLong ids = new AtomicLong();
    private final Map<Long, String> statusById = new ConcurrentHashMap<>();
    private volatile int availableUnits = 10;

    @BeforeEach
    void startFakeBank() throws IOException {
        fakeBank = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        fakeBank.createContext("/requests", this::handleRequests);
        fakeBank.createContext("/coverage", ex -> {
            StringBuilder items = new StringBuilder();
            for (var g : com.hemonet.BloodGroup.values()) {
                for (var c : com.hemonet.BloodComponent.values()) {
                    if (items.length() > 0) items.append(',');
                    items.append("{\"bloodGroup\":\"").append(g).append("\",\"component\":\"").append(c)
                            .append("\",\"available\":").append(availableUnits).append(",\"dailyDemand\":1.0}");
                }
            }
            reply(ex, 200, "{\"items\":[" + items + "]}");
        });
        fakeBank.start();
    }

    @AfterEach
    void stopFakeBank() {
        fakeBank.stop(0);
    }

    private void handleRequests(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if ("POST".equals(ex.getRequestMethod()) && path.equals("/requests")) {
            long id = ids.incrementAndGet();
            statusById.put(id, "PENDING");
            reply(ex, 201, "{\"id\":" + id + ",\"status\":\"PENDING\"}");
            return;
        }
        if ("PUT".equals(ex.getRequestMethod()) && path.endsWith("/status")) {
            long id = Long.parseLong(path.split("/")[2]);
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String target = body.contains("DELIVERED") ? "DELIVERED" : "ASSIGNED";
            String current = statusById.get(id);
            boolean ok = ("PENDING".equals(current) && target.equals("ASSIGNED"))
                    || ("ASSIGNED".equals(current) && target.equals("DELIVERED"));
            if (!ok) {
                reply(ex, 409, "{\"error\":\"no permitido\"}");
                return;
            }
            statusById.put(id, target);
            reply(ex, 200, "{\"id\":" + id + ",\"status\":\"" + target + "\"}");
            return;
        }
        reply(ex, 404, "{}");
    }

    private static void reply(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private SimulationConfig config() {
        String url = "http://localhost:" + fakeBank.getAddress().getPort();
        return new SimulationConfig(url, 1, 0, 0, 2, 0);
    }

    private static final List<CylHospital> TWO_HOSPITALS = List.of(
            new CylHospital("avila", "Ávila", "Complejo Asistencial de Ávila"),
            new CylHospital("zamora", "Zamora", "Complejo Asistencial de Zamora"));

    @Test
    void conStockTodasLasPeticionesSeAceptanYSeEntregan() {
        SimulationConfig config = config();
        SimulationState state = new SimulationState(config);
        assertTimeoutPreemptively(Duration.ofSeconds(20),
                () -> ConnectedSimulationMain.run(TWO_HOSPITALS, config, state, new WebApiClient(config)));

        assertEquals(4, state.requestsCreated.get());
        assertEquals(4, state.assigned.get());
        assertEquals(4, state.delivered.get());
        assertEquals(0, state.errors.get());
        assertTrue(statusById.values().stream().allMatch("DELIVERED"::equals));
    }

    @Test
    void sinStockLasPeticionesSeQuedanPendientesParaElCentro() {
        availableUnits = 0;
        SimulationConfig config = config();
        SimulationState state = new SimulationState(config);
        assertTimeoutPreemptively(Duration.ofSeconds(20),
                () -> ConnectedSimulationMain.run(TWO_HOSPITALS, config, state, new WebApiClient(config)));

        assertEquals(4, state.withoutStock.get());
        assertEquals(0, state.assigned.get());
        assertTrue(statusById.values().stream().allMatch("PENDING"::equals));
    }

    @Test
    void siUnaPersonaYaLaAceptoElAllocatorNoLaVuelveAAceptar() throws Exception {
        SimulationConfig config = config();
        WebApiClient api = new WebApiClient(config);
        long id = api.createRequest("avila", "Complejo Asistencial de Ávila",
                com.hemonet.BloodGroup.O_NEG, com.hemonet.BloodComponent.HEMATIES, 1, true);
        assertEquals(WebApiClient.StatusResult.OK, api.changeStatus("avila", id, "ASSIGNED"));
        assertEquals(WebApiClient.StatusResult.CONFLICT, api.changeStatus("avila", id, "ASSIGNED"));
    }

    @Test
    void losParametrosSePuedenCambiarEnMarchaYSeValidan() {
        SimulationState state = new SimulationState(config());
        state.setRequestEverySeconds(5);
        assertEquals(5, state.requestEverySeconds());
        assertTrue(state.toJson().contains("\"requestEverySeconds\":5"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> state.setRequestEverySeconds(0));
    }
}
