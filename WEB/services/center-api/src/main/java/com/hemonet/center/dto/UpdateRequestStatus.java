package com.hemonet.center.dto;

import com.hemonet.center.domain.RequestStatus;

import jakarta.validation.constraints.NotNull;

/** Cuerpo de PUT /requests/{id}/status. */
public record UpdateRequestStatus(@NotNull RequestStatus status) {
}
