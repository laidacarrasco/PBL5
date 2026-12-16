package com.hemonet.center.domain;

/**
 * AVAILABLE -> RESERVED (el centro acepta una solicitud) -> DELIVERED (la bolsa sale hacia el hospital).
 * Si se añade un estado, hay que añadirlo también en resources/db/postgres-update.sql.
 */
public enum UnitStatus {
    AVAILABLE, RESERVED, DELIVERED, TRANSFUSED, EXPIRED
}
