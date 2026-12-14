package com.hemonet.center.config;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.repository.BloodUnitRepository;
import com.hemonet.center.service.DemandReferenceService;

/**
 * Carga un stock de ejemplo al arrancar (perfiles "dev" y "demo") si la base de datos está vacía.
 * Para cada grupo y componente pone entre 1,5 y 9 días de la demanda media real de la provincia.
 * El stock es INVENTADO (no hay datos públicos de stock); la demanda de referencia es real.
 */
@Component
@Profile({ "dev", "demo" })
public class DemoDataLoader implements CommandLineRunner {

    private final BloodUnitRepository units;
    private final DemandReferenceService demand;
    private final CenterProperties center;

    public DemoDataLoader(BloodUnitRepository units, DemandReferenceService demand, CenterProperties center) {
        this.units = units;
        this.demand = demand;
        this.center = center;
    }

    @Override
    public void run(String... args) {
        if (units.count() > 0) {
            return;
        }
        // Semilla distinta por provincia: cada una tiene un stock diferente, pero siempre el mismo
        Random random = new Random(center.id().hashCode());
        List<BloodUnit> demo = new ArrayList<>();
        for (com.hemonet.center.domain.Component component : com.hemonet.center.domain.Component.values()) {
            for (BloodGroup group : BloodGroup.values()) {
                double days = 1.5 + random.nextDouble() * 7.5;
                // Hacia arriba: los grupos raros (0,1 unidades al día) tienen al menos 1 unidad
                long n = (long) Math.ceil(demand.dailyDemand(component, group) * days);
                for (int i = 0; i < n; i++) {
                    demo.add(new BloodUnit(group, component, LocalDate.now().plusDays(1 + random.nextInt(shelfLife(component)))));
                }
            }
        }
        units.saveAll(demo);
    }

    /** Días de caducidad aproximados de cada componente. */
    private static int shelfLife(com.hemonet.center.domain.Component component) {
        return switch (component) {
            case HEMATIES -> 42;
            case PLAQUETAS -> 7;
            case PLASMA -> 365;
        };
    }
}
