package com.hemonet.center.dto;

import com.hemonet.center.domain.RequestStatus;

import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo de PUT /requests/{id}/status.
 *
 * @param reason motivo del rechazo; solo va con REJECTED (lo comprueba el JSON Schema)
 */
public record UpdateRequestStatus(@NotNull RequestStatus status, String reason) {
}
