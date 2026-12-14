package com.hemonet.center.domain;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una bolsa de sangre (unidad) guardada en el centro. */
@Entity
@Table(name = "blood_unit")
public class BloodUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private BloodGroup bloodGroup;

    @Enumerated(EnumType.STRING)
    private Component component;

    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    private UnitStatus status;

    protected BloodUnit() {
        // requerido por JPA
    }

    public BloodUnit(BloodGroup bloodGroup, Component component, LocalDate expiryDate) {
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.expiryDate = expiryDate;
        this.status = UnitStatus.AVAILABLE;
    }

    public Long getId() { return id; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public Component getComponent() { return component; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public UnitStatus getStatus() { return status; }
}
