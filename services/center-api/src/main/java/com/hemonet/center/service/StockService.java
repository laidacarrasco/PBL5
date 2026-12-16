package com.hemonet.center.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemonet.center.config.CenterProperties;
import com.hemonet.center.domain.BloodRequest;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.dto.BloodUnitResponse;
import com.hemonet.center.dto.StockResponse;
import com.hemonet.center.exception.ConflictException;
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
        return new StockResponse(center.id(), center.name(), units.countUsable(LocalDate.now()));
    }

    /** Aparta las bolsas de una solicitud (las que antes caducan). Si no hay suficientes, 409 y no aparta ninguna. */
    @Transactional
    public void reserve(BloodRequest request) {
        take(request, request.getQuantity(), LocalDate.now());
    }

    /**
     * Las bolsas apartadas salen del stock. Si alguna ha caducado mientras esperaba, se cambia por otra en
     * buen estado; si no quedan, 409: no se entrega sangre caducada.
     */
    @Transactional
    public void deliver(BloodRequest request) {
        LocalDate today = LocalDate.now();
        List<BloodUnit> reserved = units.findByRequestIdAndStatus(request.getId(), UnitStatus.RESERVED);
        List<BloodUnit> expired = reserved.stream().filter(u -> u.isExpired(today)).toList();
        if (!expired.isEmpty()) {
            take(request, expired.size(), today).forEach(BloodUnit::deliver);
            expired.forEach(BloodUnit::discardAsExpired);
        }
        reserved.stream().filter(u -> u.getStatus() == UnitStatus.RESERVED).forEach(BloodUnit::deliver);
    }

    private List<BloodUnit> take(BloodRequest request, int quantity, LocalDate today) {
        List<BloodUnit> usable = units.findUsableForUpdate(request.getBloodGroup(), request.getComponent(), today);
        if (usable.size() < quantity) {
            throw new ConflictException("No hay sangre suficiente para la solicitud " + request.getId()
                    + ": hacen falta " + quantity + " y hay " + usable.size());
        }
        List<BloodUnit> taken = usable.subList(0, quantity);
        taken.forEach(u -> u.reserveFor(request.getId()));
        return taken;
    }
}
