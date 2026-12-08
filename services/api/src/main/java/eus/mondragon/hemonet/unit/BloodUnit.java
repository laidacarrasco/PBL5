package eus.mondragon.hemonet.unit;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "blood_units")
public class BloodUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BloodGroup bloodGroup;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Component component;

    @Column(nullable = false)
    private LocalDate donationDate;

    @Column(nullable = false)
    private LocalDate expiryDate;

    /** Centre or hospital currently holding the unit. */
    @Column(nullable = false)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UnitStatus status = UnitStatus.AVAILABLE;

    protected BloodUnit() { }

    public BloodUnit(BloodGroup bloodGroup, Component component, LocalDate donationDate,
                     LocalDate expiryDate, String location) {
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.donationDate = donationDate;
        this.expiryDate = expiryDate;
        this.location = location;
    }

    public Long getId() { return id; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public Component getComponent() { return component; }
    public LocalDate getDonationDate() { return donationDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getLocation() { return location; }
    public UnitStatus getStatus() { return status; }
    public void setStatus(UnitStatus status) { this.status = status; }
}
