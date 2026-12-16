package com.hemonet.center.domain;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Solicitud de unidades que hace un hospital al centro. */
@Entity
@Table(name = "blood_request")
public class BloodRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String hospital;

    @Enumerated(EnumType.STRING)
    private BloodGroup bloodGroup;

    @Enumerated(EnumType.STRING)
    private Component component;

    private int quantity;

    private boolean urgent;

    @Enumerated(EnumType.STRING)
    private RequestStatus status;

    private Instant createdAt;

    /** Por qué la rechazó el centro; null si no está rechazada. */
    private String rejectionReason;

    protected BloodRequest() {
        // requerido por JPA
    }

    public BloodRequest(String hospital, BloodGroup bloodGroup, Component component, int quantity, boolean urgent) {
        this.hospital = hospital;
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.quantity = quantity;
        this.urgent = urgent;
        this.status = RequestStatus.PENDING;
        this.createdAt = Instant.now();
    }

    /** Cambia el estado. Las reglas de qué cambio está permitido están en BloodRequestService. */
    public void changeStatus(RequestStatus newStatus) {
        this.status = newStatus;
    }

    public void reject(String reason) {
        this.status = RequestStatus.REJECTED;
        this.rejectionReason = reason;
    }

    public Long getId() { return id; }
    public String getHospital() { return hospital; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public Component getComponent() { return component; }
    public int getQuantity() { return quantity; }
    public boolean isUrgent() { return urgent; }
    public RequestStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getRejectionReason() { return rejectionReason; }
}
