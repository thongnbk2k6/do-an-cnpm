package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** Order Shipped_via Shipment (1 - 1). */
@Entity
@Table(name = "shipments")
public class Shipment {
    public enum Status { PENDING, IN_TRANSIT, DELIVERED, RETURNED }

    @Id
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private CustomerOrder order;

    @Column(length = 80)
    private String carrier;

    @Column(name = "tracking_number", length = 120)
    private String trackingNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Status status;

    protected Shipment() {}

    public Shipment(CustomerOrder order, String carrier, String trackingNumber) {
        this.id = UUID.randomUUID();
        this.order = order;
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.status = Status.PENDING;
    }

    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public String getCarrier() { return carrier; }
    public String getTrackingNumber() { return trackingNumber; }
    public Status getStatus() { return status; }

    public void setCarrier(String carrier) { this.carrier = carrier; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
    public void setStatus(Status status) { this.status = status; }
}
