package eus.mondragon.hemonet.unit;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import eus.mondragon.hemonet.validation.JsonSchemaValidated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;

/** Request body for POST /units (mirrors schemas/blood_unit.schema.json). */
@JsonSchemaValidated("schemas/blood_unit.schema.json")
public record CreateUnitDto(
        @NotNull BloodGroup bloodGroup,
        @NotNull Component component,
        @NotNull @PastOrPresent LocalDate donationDate,
        @NotNull LocalDate expiryDate,
        @NotBlank String location) { }
