package eus.mondragon.hemonet.unit;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import eus.mondragon.hemonet.validation.JsonSchemaValidated;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;

/** Request body for POST /units (mirrors schemas/blood_unit.schema.json). */
@JsonSchemaValidated("schemas/blood_unit.schema.json")
public record CreateUnitDto(
        @Schema(example = "O_NEG") @NotNull BloodGroup bloodGroup,
        @Schema(example = "RED_CELLS") @NotNull Component component,
        @Schema(example = "2026-12-01") @NotNull @PastOrPresent LocalDate donationDate,
        @Schema(example = "2027-01-12") @NotNull LocalDate expiryDate,
        @Schema(example = "Gipuzkoa") @NotBlank String location) { }
