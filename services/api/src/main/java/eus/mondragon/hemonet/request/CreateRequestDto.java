package eus.mondragon.hemonet.request;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import eus.mondragon.hemonet.validation.JsonSchemaValidated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Request body for POST /requests (mirrors schemas/hospital_request.schema.json). */
@JsonSchemaValidated("schemas/hospital_request.schema.json")
public record CreateRequestDto(
        @NotBlank String hospital,
        @NotNull BloodGroup bloodGroup,
        @NotNull Component component,
        @Min(1) @Max(50) int quantity,
        @NotNull Urgency urgency) { }
