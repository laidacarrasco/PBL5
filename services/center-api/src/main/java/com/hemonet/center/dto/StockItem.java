package com.hemonet.center.dto;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.Component;

/** Unidades disponibles de un grupo y componente. */
public record StockItem(BloodGroup bloodGroup, Component component, long available) {
}
