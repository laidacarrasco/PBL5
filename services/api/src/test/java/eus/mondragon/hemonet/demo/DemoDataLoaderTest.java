package eus.mondragon.hemonet.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import eus.mondragon.hemonet.request.HospitalRequestRepository;
import eus.mondragon.hemonet.unit.BloodUnit;
import eus.mondragon.hemonet.unit.BloodUnitRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** Uses its own in-memory database so the demo data does not reach the other tests. */
@SpringBootTest(properties = {"hemonet.demo-data=true", "spring.datasource.url=jdbc:h2:mem:demo"})
@ActiveProfiles("dev")
@Transactional
class DemoDataLoaderTest {

    @Autowired
    DemoDataLoader loader;

    @Autowired
    BloodUnitRepository units;

    @Autowired
    HospitalRequestRepository requests;

    @Test
    void loadsVariedDataAtStartup() {
        List<BloodUnit> all = units.findAll();
        LocalDate today = LocalDate.now();

        assertEquals(30, all.size());
        assertEquals(5, requests.count());
        assertEquals(8 * 3, all.stream().map(u -> List.of(u.getBloodGroup(), u.getComponent()))
                .collect(Collectors.toSet()).size(), "every group and component");
        assertTrue(all.stream().noneMatch(u -> u.getDonationDate().isAfter(today)), "no future donations");
        assertTrue(all.stream().allMatch(u -> u.getExpiryDate().isAfter(today.minusDays(1))), "none expired");
        assertTrue(all.stream().filter(u -> u.getExpiryDate().isBefore(today.plusDays(4))).count() >= 6,
                "some about to expire");
    }

    @Test
    void doesNothingIfThereIsAlreadyData() {
        units.deleteAll();
        requests.deleteAllInBatch(requests.findAll().subList(1, 5));

        loader.run(null);

        assertEquals(0, units.count());
        assertEquals(1, requests.count());
    }

    @Test
    void loadsAgainIfTheDatabaseIsEmpty() {
        units.deleteAll();
        requests.deleteAll();

        loader.run(null);

        assertEquals(30, units.count());
        assertEquals(5, requests.count());
    }
}
