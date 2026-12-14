package com.hemonet.center.dto;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.Component;

/**
 * Cobertura de un grupo y componente.
 *
 * @param available    unidades disponibles ahora
 * @param dailyDemand  unidades que se gastan de media al día
 * @param coverageDays días que dura el stock al ritmo de la demanda media
 */
public record CoverageItem(BloodGroup bloodGroup, Component component, long available, double dailyDemand,
        double coverageDays) {
}
