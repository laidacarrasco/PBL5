package eus.mondragon.hemonet.stock;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import io.swagger.v3.oas.annotations.media.Schema;

/** Number of AVAILABLE units for a group/component at a location. */
public record StockEntry(
        @Schema(example = "Gipuzkoa") String location,
        @Schema(example = "O_NEG") BloodGroup bloodGroup,
        @Schema(example = "RED_CELLS") Component component,
        @Schema(example = "3") long available) { }
