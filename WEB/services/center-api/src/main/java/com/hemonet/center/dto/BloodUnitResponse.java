package com.hemonet.center.dto;

import java.time.LocalDate;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.UnitStatus;

public record BloodUnitResponse(Long id, BloodGroup bloodGroup, Component component, LocalDate expiryDate,
        UnitStatus status) {

    public static BloodUnitResponse from(BloodUnit u) {
        return new BloodUnitResponse(u.getId(), u.getBloodGroup(), u.getComponent(), u.getExpiryDate(), u.getStatus());
    }
}
