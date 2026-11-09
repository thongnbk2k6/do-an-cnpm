package com.example.backend.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name = "inventory_adjustments")
public class InventoryAdjustment {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "staff_id", nullable = false) private User staff;
    @Column(name = "change_amount", nullable = false) private int changeAmount;
    @Column(name = "quantity_before", nullable = false) private int quantityBefore;
    @Column(name = "quantity_after", nullable = false) private int quantityAfter;
    @Column(nullable = false, length = 500) private String reason;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected InventoryAdjustment() {}
    public InventoryAdjustment(Product product, User staff, int changeAmount, int quantityBefore, int quantityAfter, String reason) {
        this.id = UUID.randomUUID(); this.product = product; this.staff = staff; this.changeAmount = changeAmount;
        this.quantityBefore = quantityBefore; this.quantityAfter = quantityAfter; this.reason = reason; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
}
