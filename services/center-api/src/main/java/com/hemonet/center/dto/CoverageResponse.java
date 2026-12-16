package com.hemonet.center.dto;

import java.util.List;

/** Respuesta de GET /coverage: cuántos días cubre el stock de la provincia. */
public record CoverageResponse(String centerId, String centerName, String province, String demandSource,
        List<CoverageItem> items) {
}
