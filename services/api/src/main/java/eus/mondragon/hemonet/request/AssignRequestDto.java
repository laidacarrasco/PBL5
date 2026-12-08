package eus.mondragon.hemonet.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Body for PUT /requests/{id}: which centre serves the request. */
public record AssignRequestDto(@Schema(example = "Gipuzkoa") @NotBlank String assignedFrom) { }
