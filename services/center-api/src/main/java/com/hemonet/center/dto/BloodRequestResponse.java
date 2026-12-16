package com.hemonet.center.dto;

import java.time.Instant;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodRequest;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.RequestStatus;

public record BloodRequestResponse(
        Long id,
        String hospital,
        BloodGroup bloodGroup,
        Component component,
        int quantity,
        boolean urgent,
        RequestStatus status,
        Instant createdAt,
        String rejectionReason) {

    public static BloodRequestResponse from(BloodRequest r) {
        return new BloodRequestResponse(r.getId(), r.getHospital(), r.getBloodGroup(), r.getComponent(),
                r.getQuantity(), r.isUrgent(), r.getStatus(), r.getCreatedAt(), r.getRejectionReason());
    }
}
