package eus.mondragon.hemonet.unit;

import eus.mondragon.hemonet.common.NotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/units")
public class BloodUnitController {

    private final BloodUnitRepository repository;

    public BloodUnitController(BloodUnitRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BloodUnit create(@Valid @RequestBody CreateUnitDto dto) {
        if (!dto.expiryDate().isAfter(dto.donationDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "expiryDate must be after donationDate");
        }
        return repository.save(new BloodUnit(dto.bloodGroup(), dto.component(),
                dto.donationDate(), dto.expiryDate(), dto.location()));
    }

    @GetMapping
    public List<BloodUnit> findAll() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public BloodUnit findById(@PathVariable Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Unit " + id + " not found"));
    }
}
