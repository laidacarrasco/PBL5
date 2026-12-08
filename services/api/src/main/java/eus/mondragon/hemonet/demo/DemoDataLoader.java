package eus.mondragon.hemonet.demo;

import static eus.mondragon.hemonet.common.BloodGroup.*;
import static eus.mondragon.hemonet.common.Component.*;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import eus.mondragon.hemonet.request.HospitalRequest;
import eus.mondragon.hemonet.request.HospitalRequestRepository;
import eus.mondragon.hemonet.request.RequestStatus;
import eus.mondragon.hemonet.request.Urgency;
import eus.mondragon.hemonet.unit.BloodUnit;
import eus.mondragon.hemonet.unit.BloodUnitRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fills an empty database with fictitious demo data at startup. It never touches a database that already has data.
 * Dates are relative to today, so there are always units about to expire.
 * Disable it with {@code hemonet.demo-data=false} (env var HEMONET_DEMO_DATA).
 */
@org.springframework.stereotype.Component
@ConditionalOnProperty("hemonet.demo-data")
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DemoDataLoader.class);
    private static final String[] LOCATIONS = {"Gipuzkoa", "Bizkaia", "Araba"};

    private final BloodUnitRepository units;
    private final HospitalRequestRepository requests;

    public DemoDataLoader(BloodUnitRepository units, HospitalRequestRepository requests) {
        this.units = units;
        this.requests = requests;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (units.count() > 0 || requests.count() > 0) {
            LOG.info("Database already has data, demo data not loaded");
            return;
        }
        units.saveAll(demoUnits(LocalDate.now()));
        requests.saveAll(demoRequests());
        LOG.info("Demo data loaded: {} units, {} requests", units.count(), requests.count());
    }

    private static List<BloodUnit> demoUnits(LocalDate today) {
        List<BloodUnit> result = new ArrayList<>();
        // One unit of every group and component (8 x 3 = 24), with different ages
        for (BloodGroup group : BloodGroup.values()) {
            int g = group.ordinal();
            for (Component component : Component.values()) {
                int daysLeft = switch (component) {
                    case RED_CELLS -> 40 - 5 * g;
                    case PLATELETS -> 5 - g % 4;
                    case PLASMA -> 355 - 40 * g;
                };
                String location = LOCATIONS[(g + component.ordinal()) % LOCATIONS.length];
                result.add(unit(group, component, today, daysLeft, location));
            }
        }
        // Plus 6 units about to expire
        result.add(unit(O_NEG, RED_CELLS, today, 1, "Gipuzkoa"));
        result.add(unit(O_POS, RED_CELLS, today, 2, "Bizkaia"));
        result.add(unit(A_POS, RED_CELLS, today, 3, "Araba"));
        result.add(unit(O_NEG, PLATELETS, today, 1, "Bizkaia"));
        result.add(unit(B_NEG, PLATELETS, today, 1, "Gipuzkoa"));
        result.add(unit(AB_POS, PLASMA, today, 2, "Araba"));
        return result;
    }

    private static BloodUnit unit(BloodGroup group, Component component, LocalDate today, int daysLeft,
                                  String location) {
        LocalDate expiry = today.plusDays(daysLeft);
        return new BloodUnit(group, component, expiry.minusDays(shelfLifeDays(component)), expiry, location);
    }

    /** Typical shelf life, only used to generate plausible donation dates. */
    private static int shelfLifeDays(Component component) {
        return switch (component) {
            case RED_CELLS -> 42;
            case PLATELETS -> 5;
            case PLASMA -> 365;
        };
    }

    private static List<HospitalRequest> demoRequests() {
        return List.of(
                request("Donostia", O_NEG, RED_CELLS, 4, Urgency.URGENT, RequestStatus.PENDING, null),
                request("Cruces", O_NEG, PLATELETS, 2, Urgency.CRITICAL, RequestStatus.PENDING, null),
                request("Txagorritxu", A_POS, RED_CELLS, 3, Urgency.ROUTINE, RequestStatus.ASSIGNED, "Gipuzkoa"),
                request("Basurto", B_POS, PLASMA, 1, Urgency.ROUTINE, RequestStatus.DELIVERED, "Bizkaia"),
                request("Galdakao", AB_NEG, PLATELETS, 1, Urgency.URGENT, RequestStatus.CANCELLED, null));
    }

    private static HospitalRequest request(String hospital, BloodGroup group, Component component, int quantity,
                                           Urgency urgency, RequestStatus status, String assignedFrom) {
        HospitalRequest request = new HospitalRequest(hospital, group, component, quantity, urgency);
        request.setStatus(status);
        request.setAssignedFrom(assignedFrom);
        return request;
    }
}
