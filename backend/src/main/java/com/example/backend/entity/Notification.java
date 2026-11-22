package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Customer Receives Notification (1 - N); Notification About Order (N - 1, tùy chọn). */
@Entity
@Table(name = "notifications")
public class Notification {
    public enum Channel { EMAIL, SMS, IN_APP }
    public enum Status { PENDING, SENT, FAILED, READ }

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private CustomerOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Channel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Notification() {}

    public Notification(Customer customer, CustomerOrder order, Channel channel) {
        this.id = UUID.randomUUID();
        this.customer = customer;
        this.order = order;
        this.channel = channel;
        this.status = Status.PENDING;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public CustomerOrder getOrder() { return order; }
    public Channel getChannel() { return channel; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(Status status) { this.status = status; }
}
