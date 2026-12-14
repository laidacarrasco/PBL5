package com.hemonet.center.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemonet.center.config.CenterProperties;
import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.dto.CoverageItem;
import com.hemonet.center.dto.CoverageResponse;
import com.hemonet.center.dto.StockItem;
import com.hemonet.center.repository.BloodUnitRepository;

/** Calcula cuántos días cubre el stock disponible frente a la demanda media diaria. */
@Service
@Transactional(readOnly = true)
public class CoverageService {

    static final String DEMAND_SOURCE = "Demanda media diaria de referencia: F01 2025 repartida por grupo con F16 2025";

    private final BloodUnitRepository units;
    private final DemandReferenceService demand;
    private final CenterProperties center;

    public CoverageService(BloodUnitRepository units, DemandReferenceService demand, CenterProperties center) {
        this.units = units;
        this.demand = demand;
        this.center = center;
    }

    public CoverageResponse coverage() {
        Map<String, Long> available = new HashMap<>();
        for (StockItem s : units.countByStatus(UnitStatus.AVAILABLE)) {
            available.put(key(s.component(), s.bloodGroup()), s.available());
        }
        List<CoverageItem> items = new ArrayList<>();
        for (Component c : Component.values()) {
            for (BloodGroup g : BloodGroup.values()) {
                long n = available.getOrDefault(key(c, g), 0L);
                double perDay = demand.dailyDemand(c, g);
                items.add(new CoverageItem(g, c, n, round(perDay), round(days(n, perDay))));
            }
        }
        return new CoverageResponse(center.id(), center.name(), center.province(), DEMAND_SOURCE, items);
    }

    /** Días de cobertura. Sin demanda, el stock no se gasta: se devuelve un valor alto fijo. */
    static double days(long available, double perDay) {
        return perDay <= 0 ? 999 : available / perDay;
    }

    private static double round(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static String key(Component c, BloodGroup g) {
        return c + "|" + g;
    }
}
