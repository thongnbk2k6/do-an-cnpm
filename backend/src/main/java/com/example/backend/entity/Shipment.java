package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Order Shipped_via Shipment (1 - 1).
 * Vòng đời: PENDING → IN_TRANSIT → DELIVERED
 *                         ↓   ↑ (giao lại)
 *                   DELIVERY_FAILED → RETURNED
 */
@Entity
@Table(name = "shipments")
public class Shipment {
    public enum Status { PENDING, IN_TRANSIT, DELIVERY_FAILED, DELIVERED, RETURNED }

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

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "shipped_at")
    private Instant shippedAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    protected Shipment() {}

    public Shipment(CustomerOrder order, String carrier, String trackingNumber, Instant now) {
        this.id = UUID.randomUUID();
        this.order = Objects.requireNonNull(order, "order");
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
        this.status = Status.PENDING;
        this.createdAt = Objects.requireNonNull(now, "createdAt");
    }

    /** Shipper lấy hàng (PENDING) hoặc giao lại sau lần thất bại (DELIVERY_FAILED). */
    public void markInTransit(Instant now) {
        require(status == Status.PENDING || status == Status.DELIVERY_FAILED, "Shipment cannot be picked up");
        if (shippedAt == null) shippedAt = Objects.requireNonNull(now, "shippedAt");
        status = Status.IN_TRANSIT;
    }

    public void markDelivered(Instant now) {
        require(status == Status.IN_TRANSIT, "Shipment is not in transit");
        deliveredAt = Objects.requireNonNull(now, "deliveredAt");
        status = Status.DELIVERED;
    }

    public void markFailed() {
        require(status == Status.IN_TRANSIT, "Shipment is not in transit");
        failedAttempts++;
        status = Status.DELIVERY_FAILED;
    }

    public void markReturned(Instant now) {
        require(status == Status.DELIVERY_FAILED, "Only a failed shipment can be returned");
        returnedAt = Objects.requireNonNull(now, "returnedAt");
        status = Status.RETURNED;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public String getCarrier() { return carrier; }
    public String getTrackingNumber() { return trackingNumber; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getShippedAt() { return shippedAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Instant getReturnedAt() { return returnedAt; }
    public int getFailedAttempts() { return failedAttempts; }

    /** Sửa thông tin vận đơn khi nhập nhầm, chỉ cho phép trước khi shipper lấy hàng. */
    public void updateTracking(String carrier, String trackingNumber) {
        require(status == Status.PENDING, "Tracking can only be changed before pickup");
        this.carrier = carrier;
        this.trackingNumber = trackingNumber;
    }
}
