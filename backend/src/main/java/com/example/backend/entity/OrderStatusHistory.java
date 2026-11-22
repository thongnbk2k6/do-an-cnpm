package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Order Has_history OrderStatusHistory; User Changes OrderStatusHistory. */
@Entity
@Table(name = "order_status_history")
public class OrderStatusHistory {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by")
    private User changedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 40)
    private OrderStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 40)
    private OrderStatus newStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected OrderStatusHistory() {}

    public OrderStatusHistory(CustomerOrder order, User changedBy, OrderStatus previousStatus, OrderStatus newStatus) {
        this.id = UUID.randomUUID();
        this.order = order;
        this.changedBy = changedBy;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public User getChangedBy() { return changedBy; }
    public OrderStatus getPreviousStatus() { return previousStatus; }
    public OrderStatus getNewStatus() { return newStatus; }
    public Instant getCreatedAt() { return createdAt; }
}
