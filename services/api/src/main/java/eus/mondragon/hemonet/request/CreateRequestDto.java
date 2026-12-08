package eus.mondragon.hemonet.request;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import eus.mondragon.hemonet.validation.JsonSchemaValidated;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Request body for POST /requests (mirrors schemas/hospital_request.schema.json). */
@JsonSchemaValidated("schemas/hospital_request.schema.json")
public record CreateRequestDto(
        @Schema(example = "Donostia") @NotBlank String hospital,
        @Schema(example = "O_NEG") @NotNull BloodGroup bloodGroup,
        @Schema(example = "RED_CELLS") @NotNull Component component,
        @Schema(example = "2") @Min(1) @Max(50) int quantity,
        @Schema(example = "URGENT") @NotNull Urgency urgency) { }
