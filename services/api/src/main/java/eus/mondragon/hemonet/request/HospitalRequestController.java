package eus.mondragon.hemonet.request;

import eus.mondragon.hemonet.common.NotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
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

    @GetMapping
    public List<HospitalRequest> findAll() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public HospitalRequest findById(@PathVariable Long id) {
        return get(id);
    }

    /** Assign (or manually reassign) the centre that serves the request. */
    @PutMapping("/{id}")
    public HospitalRequest assign(@PathVariable Long id, @Valid @RequestBody AssignRequestDto dto) {
        HospitalRequest request = get(id);
        request.setAssignedFrom(dto.assignedFrom());
        request.setStatus(RequestStatus.ASSIGNED);
        return repository.save(request);
    }

    /** Close the request as delivered. Kept in the DB for traceability. */
    @DeleteMapping("/{id}")
    public HospitalRequest close(@PathVariable Long id) {
        HospitalRequest request = get(id);
        request.setStatus(RequestStatus.DELIVERED);
        return repository.save(request);
    }

    private HospitalRequest get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Request " + id + " not found"));
    }
}
