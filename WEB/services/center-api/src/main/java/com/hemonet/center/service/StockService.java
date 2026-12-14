package com.hemonet.center.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemonet.center.config.CenterProperties;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.dto.BloodUnitResponse;
import com.hemonet.center.dto.StockResponse;
import com.hemonet.center.repository.BloodUnitRepository;

@Service
@Transactional(readOnly = true)
public class StockService {

    private final BloodUnitRepository units;
    private final CenterProperties center;

    public StockService(BloodUnitRepository units, CenterProperties center) {
        this.units = units;
        this.center = center;
    }

    public List<BloodUnitResponse> listUnits() {
        return units.findAll().stream().map(BloodUnitResponse::from).toList();
    }

    public StockResponse currentStock() {
        return new StockResponse(center.id(), center.name(), units.countByStatus(UnitStatus.AVAILABLE));
    }
}
