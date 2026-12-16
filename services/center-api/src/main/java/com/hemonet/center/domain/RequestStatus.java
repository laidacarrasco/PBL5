package com.hemonet.center.domain;

/** Si se añade un estado, hay que añadirlo también en resources/db/postgres-update.sql. */
public enum RequestStatus {
    PENDING, ASSIGNED, DELIVERED, CANCELLED, REJECTED
}
