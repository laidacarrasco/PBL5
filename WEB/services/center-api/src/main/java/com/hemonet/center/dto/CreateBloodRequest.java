package com.hemonet.center.dto;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.Component;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo de POST /requests. El JSON se valida primero contra
 * contracts/json-schema/blood-request.schema.json y después con Bean Validation.
 */
public record CreateBloodRequest(
        @NotBlank String hospital,
        @NotNull BloodGroup bloodGroup,
        @NotNull Component component,
        @Min(1) @Max(50) int quantity,
        boolean urgent) {
}
