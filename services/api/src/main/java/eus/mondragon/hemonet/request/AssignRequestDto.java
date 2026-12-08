package eus.mondragon.hemonet.request;

import jakarta.validation.constraints.NotBlank;

/** Body for PUT /requests/{id}: which centre serves the request. */
public record AssignRequestDto(@NotBlank String assignedFrom) { }
