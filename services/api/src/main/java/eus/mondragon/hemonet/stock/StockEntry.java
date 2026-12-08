package eus.mondragon.hemonet.stock;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;

/** Number of AVAILABLE units for a group/component at a location. */
public record StockEntry(String location, BloodGroup bloodGroup, Component component, long available) { }
