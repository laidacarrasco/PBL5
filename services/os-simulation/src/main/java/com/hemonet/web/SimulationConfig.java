package com.hemonet.web;

import java.util.Map;

/**
 * Parámetros de la simulación conectada, leídos de variables de entorno.
 *
 * SIM_BANK_URL_PATTERN       URL de la API de cada provincia. {id} = avila…zamora, {port} = 8101…8109.
 *                            Por defecto http://localhost:{port} (fuera de Docker).
 *                            En Docker: http://bank-{id}:8080
 * SIM_REQUEST_EVERY_SECONDS  Cada cuántos segundos pide cada hospital (por defecto 60).
 * SIM_ALLOCATOR_DELAY_SECONDS Segundos que espera el Allocator antes de atender una petición (por defecto 15),
 *                            para que se vea «Pendiente» en la web.
 * SIM_DELIVERY_SECONDS       Segundos entre «Aceptada» y «Entregada» (transporte, por defecto 30).
 * SIM_REQUESTS_PER_HOSPITAL  Peticiones por hospital; 0 = sin fin (por defecto 0).
 * SIM_STATUS_PORT            Puerto de la API de estado y control de la simulación (por defecto 8090).
 */
public record SimulationConfig(String bankUrlPattern, long requestEverySeconds, long allocatorDelaySeconds,
                               long deliverySeconds, int requestsPerHospital, int statusPort) {

    public static SimulationConfig fromEnv() {
        Map<String, String> env = System.getenv();
        return new SimulationConfig(
                env.getOrDefault("SIM_BANK_URL_PATTERN", "http://localhost:{port}"),
                Long.parseLong(env.getOrDefault("SIM_REQUEST_EVERY_SECONDS", "60")),
                Long.parseLong(env.getOrDefault("SIM_ALLOCATOR_DELAY_SECONDS", "15")),
                Long.parseLong(env.getOrDefault("SIM_DELIVERY_SECONDS", "30")),
                Integer.parseInt(env.getOrDefault("SIM_REQUESTS_PER_HOSPITAL", "0")),
                Integer.parseInt(env.getOrDefault("SIM_STATUS_PORT", "8090")));
    }

    public String bankUrl(String provinceId) {
        int port = 8101 + CylHospital.PROVINCE_IDS.indexOf(provinceId);
        return bankUrlPattern.replace("{id}", provinceId).replace("{port}", String.valueOf(port));
    }
}
