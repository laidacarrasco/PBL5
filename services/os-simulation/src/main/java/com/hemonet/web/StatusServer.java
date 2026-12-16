package com.hemonet.web;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Pequeña API HTTP de la simulación para verla y controlarla mientras corre
 * (servidor HTTP incluido en el JDK, sin librerías):
 *
 *   GET  /status  -> contadores y parámetros actuales (JSON)
 *   PUT  /config  -> cambia parámetros, p. ej. {"requestEverySeconds":30,"deliverySeconds":10}
 *   POST /pause   -> los hospitales dejan de pedir (el Allocator sigue atendiendo lo que hay)
 *   POST /resume  -> vuelven a pedir
 */
public class StatusServer {

    private final SimulationState state;
    private HttpServer server;

    public StatusServer(SimulationState state) {
        this.state = state;
    }

    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/status", ex -> {
            if (!"GET".equals(ex.getRequestMethod())) { reply(ex, 405, "{\"error\":\"Usa GET\"}"); return; }
            reply(ex, 200, state.toJson());
        });
        server.createContext("/config", ex -> {
            if (!"PUT".equals(ex.getRequestMethod())) { reply(ex, 405, "{\"error\":\"Usa PUT\"}"); return; }
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            try {
                Long every = number(body, "requestEverySeconds");
                Long delay = number(body, "allocatorDelaySeconds");
                Long delivery = number(body, "deliverySeconds");
                if (every == null && delay == null && delivery == null) {
                    reply(ex, 400, "{\"error\":\"Indica requestEverySeconds, allocatorDelaySeconds o deliverySeconds\"}");
                    return;
                }
                if (every != null) state.setRequestEverySeconds(every);
                if (delay != null) state.setAllocatorDelaySeconds(delay);
                if (delivery != null) state.setDeliverySeconds(delivery);
                System.out.println("[CONTROL] Nueva configuración: " + body.strip());
                reply(ex, 200, state.toJson());
            } catch (IllegalArgumentException e) {
                reply(ex, 400, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        });
        server.createContext("/pause", ex -> toggle(ex, true));
        server.createContext("/resume", ex -> toggle(ex, false));
        server.start();
        System.out.println("[CONTROL] API de la simulación en http://localhost:" + port + "/status");
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void toggle(HttpExchange ex, boolean pause) throws IOException {
        if (!"POST".equals(ex.getRequestMethod())) { reply(ex, 405, "{\"error\":\"Usa POST\"}"); return; }
        state.paused.set(pause);
        System.out.println(pause ? "[CONTROL] Simulación en pausa" : "[CONTROL] Simulación reanudada");
        reply(ex, 200, state.toJson());
    }

    private static Long number(String json, String field) {
        Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*(-?\\d+)").matcher(json);
        return m.find() ? Long.parseLong(m.group(1)) : null;
    }

    private static void reply(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
