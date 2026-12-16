package com.hemonet.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.hemonet.BloodComponent;
import com.hemonet.BloodGroup;
import com.hemonet.HospitalRequest;
import com.hemonet.PriorityLevel;
import com.hemonet.RequestQueue;

/**
 * Simulación de SO conectada a la web.
 *
 * Es la misma idea que HemoNetAllocateMain (hilos de hospital que piden, una RequestQueue con
 * prioridad y un hilo Allocator que atiende), pero la base de datos de la web es la que manda:
 *  - cada hilo de hospital crea su solicitud en la API de su provincia (POST /requests);
 *  - el Allocator consulta el stock en la web (GET /coverage) y, si hay, la acepta
 *    (PUT /requests/{id}/status -> ASSIGNED);
 *  - un hilo de transporte la marca como entregada pasado un tiempo (-> DELIVERED).
 * Si no hay stock, la solicitud se queda pendiente en la web para que la atienda el centro.
 * El inventario y las neveras en memoria de la versión original no se usan aquí.
 */
public class ConnectedSimulationMain {

    public static void main(String[] args) throws Exception {
        SimulationConfig config = SimulationConfig.fromEnv();
        SimulationState state = new SimulationState(config);
        WebApiClient api = new WebApiClient(config);
        StatusServer statusServer = new StatusServer(state);
        statusServer.start(config.statusPort());
        run(CylHospital.ALL, config, state, api);
        statusServer.stop();   // solo se llega aquí si SIM_REQUESTS_PER_HOSPITAL > 0
    }

    public static void run(List<CylHospital> hospitals, SimulationConfig config, SimulationState state,
                           WebApiClient api) throws InterruptedException {
        RequestQueue queue = new RequestQueue();
        ScheduledExecutorService transport = Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, "Transport"));

        System.out.printf("[SIM] %d hospitales de CyL, una petición cada %d s por hospital. API: %s%n",
                hospitals.size(), state.requestEverySeconds(), config.bankUrl("{id}"));

        Thread allocator = new Thread(() -> allocatorLoop(queue, api, state, transport), "Allocator");
        allocator.start();

        List<Thread> hospitalThreads = new ArrayList<>();
        for (int i = 0; i < hospitals.size(); i++) {
            CylHospital h = hospitals.get(i);
            int offset = i;
            Thread t = new Thread(() -> hospitalLoop(h, offset, hospitals.size(), queue, api, state,
                    config.requestsPerHospital()), h.name());
            hospitalThreads.add(t);
            t.start();
        }

        for (Thread t : hospitalThreads) {
            t.join();
        }
        queue.closeAndWakeAll();
        allocator.join();
        transport.shutdown();
        transport.awaitTermination(state.deliverySeconds() + 30, TimeUnit.SECONDS);
        System.out.println("[SIM] Fin. Estado: " + state.toJson());
    }

    /** Hilo de un hospital: pide sangre a la API de su provincia y deja la petición en la cola. */
    static void hospitalLoop(CylHospital h, int offset, int hospitalCount, RequestQueue queue, WebApiClient api,
                             SimulationState state, int requestsPerHospital) {
        try {
            // Escalonado para que no pidan todos a la vez
            Thread.sleep(state.requestEverySeconds() * 1000L * offset / Math.max(1, hospitalCount));
            for (int step = 0; requestsPerHospital == 0 || step < requestsPerHospital; ) {
                if (state.paused.get()) {
                    Thread.sleep(1000);
                    continue;
                }
                // Mismo patrón que la simulación original (createRequestForStep), desplazado por hospital
                int k = step + offset;
                BloodGroup g = BloodGroup.values()[k % BloodGroup.values().length];
                BloodComponent c = BloodComponent.values()[k % BloodComponent.values().length];
                PriorityLevel p = (k % 3 == 0) ? PriorityLevel.URGENT : PriorityLevel.ROUTINE;
                int units = 1;
                try {
                    long webId = api.createRequest(h.provinceId(), h.name(), g, c, units, p != PriorityLevel.ROUTINE);
                    state.requestsCreated.incrementAndGet();
                    System.out.printf("[%s] REQUESTS %dx %s (%s) [%s] -> web %s #%d%n",
                            h.name(), units, g, c, p, h.provinceName(), webId);
                    queue.put(new WebHospitalRequest(state.sequence.incrementAndGet(), h.name(), g, c, units, p,
                            webId, h.provinceId()));
                } catch (IOException e) {
                    state.errors.incrementAndGet();
                    System.out.printf("[%s] ERROR al pedir a la web de %s: %s%n", h.name(), h.provinceName(), e.getMessage());
                }
                step++;
                Thread.sleep(state.requestEverySeconds() * 1000L);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Hilo Allocator: atiende por prioridad, mirando el stock que hay en la web. */
    static void allocatorLoop(RequestQueue queue, WebApiClient api, SimulationState state,
                              ScheduledExecutorService transport) {
        try {
            while (true) {
                HospitalRequest next = queue.take();
                if (next == null) {
                    break;
                }
                WebHospitalRequest req = (WebHospitalRequest) next;
                // Deja la petición unos segundos «Pendiente» para que se vea en la web
                double wait = state.allocatorDelaySeconds() - req.ageSeconds();
                if (wait > 0) {
                    Thread.sleep((long) (wait * 1000));
                }
                try {
                    int available = api.availableUnits(req.getProvinceId(), req.getGroup(), req.getComponent());
                    if (available < req.getUnitsNeeded()) {
                        state.withoutStock.incrementAndGet();
                        System.out.printf("[ALLOCATOR] SIN STOCK %s (%s) en %s para #%d: queda pendiente para el centro%n",
                                req.getGroup(), req.getComponent(), req.getProvinceId(), req.getWebId());
                        continue;
                    }
                    if (api.changeStatus(req.getProvinceId(), req.getWebId(), "ASSIGNED") == WebApiClient.StatusResult.CONFLICT) {
                        state.alreadyHandled.incrementAndGet();
                        System.out.printf("[ALLOCATOR] #%d: la web no deja aceptarla (ya atendida, cancelada o sin sangre suficiente)%n", req.getWebId());
                        continue;
                    }
                    state.assigned.incrementAndGet();
                    System.out.printf("[ALLOCATOR] ASSIGNED #%d %dx %s (%s) -> %s (%s)%n", req.getWebId(),
                            req.getUnitsNeeded(), req.getGroup(), req.getComponent(), req.getHospitalId(), req.getPriority());
                    transport.schedule(() -> deliver(req, api, state), state.deliverySeconds(), TimeUnit.SECONDS);
                } catch (IOException e) {
                    state.errors.incrementAndGet();
                    System.out.printf("[ALLOCATOR] ERROR con la web en #%d: %s%n", req.getWebId(), e.getMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Hilo de transporte: la unidad llega al hospital. */
    static void deliver(WebHospitalRequest req, WebApiClient api, SimulationState state) {
        try {
            if (api.changeStatus(req.getProvinceId(), req.getWebId(), "DELIVERED") == WebApiClient.StatusResult.OK) {
                state.delivered.incrementAndGet();
                System.out.printf("[TRANSPORT] DELIVERED #%d -> %s%n", req.getWebId(), req.getHospitalId());
            } else {
                state.alreadyHandled.incrementAndGet();
            }
        } catch (IOException | InterruptedException e) {
            state.errors.incrementAndGet();
            System.out.printf("[TRANSPORT] ERROR al entregar #%d: %s%n", req.getWebId(), e.getMessage());
        }
    }
}
