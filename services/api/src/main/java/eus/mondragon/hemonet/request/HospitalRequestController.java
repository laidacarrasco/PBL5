package eus.mondragon.hemonet.request;

import eus.mondragon.hemonet.common.NotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/requests")
public class HospitalRequestController {

    private final HospitalRequestRepository repository;

    public HospitalRequestController(HospitalRequestRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HospitalRequest create(@Valid @RequestBody CreateRequestDto dto) {
        return repository.save(new HospitalRequest(dto.hospital(), dto.bloodGroup(),
                dto.component(), dto.quantity(), dto.urgency()));
    }

    /** Optional filters: ?status=PENDING&hospital=Donostia (hospital: exact name, case-insensitive). */
    @GetMapping
    public List<HospitalRequest> find(@RequestParam(required = false) RequestStatus status,
                                      @RequestParam(required = false) String hospital) {
        Specification<HospitalRequest> filter = Specification.where(null);
        if (status != null) {
            filter = filter.and((request, query, cb) -> cb.equal(request.get("status"), status));
        }
        if (StringUtils.hasText(hospital)) {
            filter = filter.and((request, query, cb) ->
                    cb.equal(cb.lower(request.get("hospital")), hospital.toLowerCase(Locale.ROOT)));
        }
        return repository.findAll(filter, Sort.by("id"));
    }

    @GetMapping("/{id}")
    public HospitalRequest findById(@PathVariable Long id) {
        return get(id);
    }

    /** Assign (or manually reassign) the centre that serves the request. */
    @PutMapping("/{id}")
    public HospitalRequest assign(@PathVariable Long id, @Valid @RequestBody AssignRequestDto dto) {
        HospitalRequest request = get(id);
        request.assignTo(dto.assignedFrom());
        return repository.save(request);
    }

    /** Close the request as delivered. Kept in the DB for traceability. */
    @DeleteMapping("/{id}")
    public HospitalRequest close(@PathVariable Long id) {
        HospitalRequest request = get(id);
        request.deliver();
        return repository.save(request);
    }

    private HospitalRequest get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Request " + id + " not found"));
    }
}
