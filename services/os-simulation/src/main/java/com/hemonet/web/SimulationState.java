package com.hemonet.web;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Estado compartido de la simulación conectada: contadores y parámetros que se pueden
 * consultar y cambiar mientras corre (desde StatusServer). Todo es atómico o volatile,
 * así que los hilos de hospital, el Allocator, el transporte y el servidor HTTP
 * pueden leerlo y escribirlo a la vez sin locks adicionales.
 */
public class SimulationState {

    final AtomicLong requestsCreated = new AtomicLong();
    final AtomicLong assigned = new AtomicLong();
    final AtomicLong delivered = new AtomicLong();
    final AtomicLong alreadyHandled = new AtomicLong();   // 409: la aceptó o canceló otra persona antes
    final AtomicLong withoutStock = new AtomicLong();
    final AtomicLong errors = new AtomicLong();
    final AtomicLong sequence = new AtomicLong();
    final AtomicBoolean paused = new AtomicBoolean(false);

    private volatile long requestEverySeconds;
    private volatile long allocatorDelaySeconds;
    private volatile long deliverySeconds;

    public SimulationState(SimulationConfig config) {
        this.requestEverySeconds = config.requestEverySeconds();
        this.allocatorDelaySeconds = config.allocatorDelaySeconds();
        this.deliverySeconds = config.deliverySeconds();
    }

    public long requestEverySeconds() { return requestEverySeconds; }
    public long allocatorDelaySeconds() { return allocatorDelaySeconds; }
    public long deliverySeconds() { return deliverySeconds; }

    public void setRequestEverySeconds(long s) { requestEverySeconds = requireAtLeast(s, 1); }
    public void setAllocatorDelaySeconds(long s) { allocatorDelaySeconds = requireAtLeast(s, 0); }
    public void setDeliverySeconds(long s) { deliverySeconds = requireAtLeast(s, 0); }

    private static long requireAtLeast(long value, long min) {
        if (value < min) {
            throw new IllegalArgumentException("El valor debe ser >= " + min);
        }
        return value;
    }

    /** Estado en JSON para GET /status. */
    public String toJson() {
        return "{\"paused\":" + paused.get()
                + ",\"requestsCreated\":" + requestsCreated.get()
                + ",\"assigned\":" + assigned.get()
                + ",\"delivered\":" + delivered.get()
                + ",\"alreadyHandled\":" + alreadyHandled.get()
                + ",\"withoutStock\":" + withoutStock.get()
                + ",\"errors\":" + errors.get()
                + ",\"config\":{\"requestEverySeconds\":" + requestEverySeconds
                + ",\"allocatorDelaySeconds\":" + allocatorDelaySeconds
                + ",\"deliverySeconds\":" + deliverySeconds + "}}";
    }
}
