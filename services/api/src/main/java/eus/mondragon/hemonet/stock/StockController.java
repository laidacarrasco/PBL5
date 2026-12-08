package eus.mondragon.hemonet.stock;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import eus.mondragon.hemonet.unit.BloodUnit;
import eus.mondragon.hemonet.unit.BloodUnitRepository;
import eus.mondragon.hemonet.unit.UnitStatus;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.*;

/**
 * GET /stock — the "discovery" endpoint Node-RED calls on every centre.
 * Optional filters: ?group=O_NEG&component=PLATELETS&location=Gipuzkoa
 */
@RestController
@RequestMapping("/stock")
public class StockController {

    private final BloodUnitRepository repository;

    public StockController(BloodUnitRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<StockEntry> stock(@RequestParam(required = false) BloodGroup group,
                                  @RequestParam(required = false) Component component,
                                  @RequestParam(required = false) String location) {
        Map<List<Object>, Long> counts = repository.findAll().stream()
                .filter(u -> u.getStatus() == UnitStatus.AVAILABLE)
                .filter(u -> group == null || u.getBloodGroup() == group)
                .filter(u -> component == null || u.getComponent() == component)
                .filter(u -> location == null || u.getLocation().equalsIgnoreCase(location))
                .collect(Collectors.groupingBy(
                        (BloodUnit u) -> List.<Object>of(u.getLocation(), u.getBloodGroup(), u.getComponent()),
                        Collectors.counting()));

        return counts.entrySet().stream()
                .map(e -> new StockEntry((String) e.getKey().get(0), (BloodGroup) e.getKey().get(1),
                        (Component) e.getKey().get(2), e.getValue()))
                .sorted(Comparator.comparing(StockEntry::location)
                        .thenComparing(StockEntry::bloodGroup)
                        .thenComparing(StockEntry::component))
                .toList();
    }
}
