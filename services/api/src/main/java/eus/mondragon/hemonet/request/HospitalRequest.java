package eus.mondragon.hemonet.request;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import eus.mondragon.hemonet.common.ConflictException;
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

    /** Assign, or reassign, the centre that serves the request. Not allowed once it is closed. */
    public void assignTo(String centre) {
        if (status == RequestStatus.DELIVERED || status == RequestStatus.CANCELLED) {
            throw new ConflictException("Request " + id + " is " + status + " and can no longer be assigned");
        }
        assignedFrom = centre;
        status = RequestStatus.ASSIGNED;
    }

    /** Close the request as delivered. Only a request that a centre is serving can be delivered. */
    public void deliver() {
        if (status != RequestStatus.ASSIGNED) {
            throw new ConflictException("Request " + id + " is " + status + ", only ASSIGNED requests can be closed");
        }
        status = RequestStatus.DELIVERED;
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
