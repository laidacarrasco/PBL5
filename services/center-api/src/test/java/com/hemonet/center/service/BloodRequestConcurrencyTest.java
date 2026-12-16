package com.hemonet.center.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.RequestStatus;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.dto.CreateBloodRequest;
import com.hemonet.center.exception.ConflictException;
import com.hemonet.center.repository.BloodUnitRepository;

/** Dos personas hacen a la vez dos cosas que no pueden ser verdad al mismo tiempo: solo puede ganar una. */
@SpringBootTest
class BloodRequestConcurrencyTest {

    private static final int ROUNDS = 50;

    @Autowired
    private BloodRequestService service;

    @Autowired
    private BloodUnitRepository units;

    /** Si los dos recibieran un «OK», el centro prepararía sangre que nadie espera. */
    @Test
    void siSeAceptaYSeCancelaALaVezSoloGanaUno() throws Exception {
        addUnits(BloodGroup.O_NEG, Component.HEMATIES, ROUNDS); // que no falte sangre: aquí no es lo que se prueba
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            for (int i = 0; i < ROUNDS; i++) {
                Long id = service.create(new CreateBloodRequest(
                        "Hospital de prueba", BloodGroup.O_NEG, Component.HEMATIES, 1, true)).id();
                // La barrera hace que los dos hilos salgan a la vez
                CyclicBarrier start = new CyclicBarrier(2);
                Future<Boolean> accepted = threads.submit(attempt(start, () -> service.changeStatus(id, RequestStatus.ASSIGNED, null)));
                Future<Boolean> cancelled = threads.submit(attempt(start, () -> service.cancel(id)));

                boolean centerWon = accepted.get(10, TimeUnit.SECONDS);
                boolean hospitalWon = cancelled.get(10, TimeUnit.SECONDS);

                assertThat(centerWon ^ hospitalWon)
                        .as("ronda %d: aceptada=%s, cancelada=%s", i, centerWon, hospitalWon)
                        .isTrue();
                assertThat(service.get(id).status())
                        .isEqualTo(centerWon ? RequestStatus.ASSIGNED : RequestStatus.CANCELLED);
            }
        } finally {
            threads.shutdownNow();
        }
    }

    /** Solo quedan 3 bolsas y dos solicitudes de 3 se aceptan a la vez: ninguna bolsa se promete dos veces. */
    @Test
    void lasUltimasBolsasNoSePrometenADosHospitales() throws Exception {
        BloodGroup group = BloodGroup.AB_NEG;
        Component component = Component.PLASMA;
        units.deleteAll(units.findAll().stream()
                .filter(u -> u.getBloodGroup() == group && u.getComponent() == component).toList());
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            for (int i = 0; i < ROUNDS; i++) {
                addUnits(group, component, 3);
                Long a = service.create(new CreateBloodRequest("Hospital A", group, component, 3, true)).id();
                Long b = service.create(new CreateBloodRequest("Hospital B", group, component, 3, true)).id();
                CyclicBarrier start = new CyclicBarrier(2);
                Future<Boolean> first = threads.submit(attempt(start, () -> service.changeStatus(a, RequestStatus.ASSIGNED, null)));
                Future<Boolean> second = threads.submit(attempt(start, () -> service.changeStatus(b, RequestStatus.ASSIGNED, null)));

                boolean aWon = first.get(10, TimeUnit.SECONDS);
                boolean bWon = second.get(10, TimeUnit.SECONDS);

                assertThat(aWon ^ bWon).as("ronda %d: A=%s, B=%s", i, aWon, bWon).isTrue();
                assertThat(units.findByRequestIdAndStatus(aWon ? a : b, UnitStatus.RESERVED)).hasSize(3);
                assertThat(units.findByRequestIdAndStatus(aWon ? b : a, UnitStatus.RESERVED)).isEmpty();
            }
        } finally {
            threads.shutdownNow();
        }
    }

    private void addUnits(BloodGroup group, Component component, int n) {
        for (int i = 0; i < n; i++) {
            units.save(new BloodUnit(group, component, LocalDate.now().plusDays(30)));
        }
    }

    /** Devuelve true si la operación se ha hecho y false si el servicio la ha rechazado (409). */
    private static Callable<Boolean> attempt(CyclicBarrier start, Callable<?> operation) {
        return () -> {
            start.await(5, TimeUnit.SECONDS);
            try {
                operation.call();
                return true;
            } catch (ConflictException e) {
                return false;
            }
        };
    }
}
