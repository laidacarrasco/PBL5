package eus.mondragon.hemonet.request;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "hospital_requests")
public class HospitalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String hospital;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BloodGroup bloodGroup;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Component component;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Urgency urgency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status = RequestStatus.PENDING;

    /** Centre that will serve the request (set by Node-RED or manually). */
    private String assignedFrom;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected HospitalRequest() { }

    public HospitalRequest(String hospital, BloodGroup bloodGroup, Component component,
                           int quantity, Urgency urgency) {
        this.hospital = hospital;
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.quantity = quantity;
        this.urgency = urgency;
    }

    public Long getId() { return id; }
    public String getHospital() { return hospital; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public Component getComponent() { return component; }
    public int getQuantity() { return quantity; }
    public Urgency getUrgency() { return urgency; }
    public RequestStatus getStatus() { return status; }
    public void setStatus(RequestStatus status) { this.status = status; }
    public String getAssignedFrom() { return assignedFrom; }
    public void setAssignedFrom(String assignedFrom) { this.assignedFrom = assignedFrom; }
    public Instant getCreatedAt() { return createdAt; }
}
