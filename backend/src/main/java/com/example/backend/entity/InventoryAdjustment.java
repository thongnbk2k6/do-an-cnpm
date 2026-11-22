package com.example.backend.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
/** Staff Performs InventoryAdjustment, InventoryAdjustment Adjusts Product. */
@Entity @Table(name = "inventory_adjustments")
public class InventoryAdjustment {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "staff_id", nullable = false) private Staff staff;
    @Column(name = "quantity_change", nullable = false) private int quantityChange;
    @Column(name = "quantity_before", nullable = false) private int quantityBefore;
    @Column(name = "quantity_after", nullable = false) private int quantityAfter;
    @Column(nullable = false, length = 500) private String reason;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected InventoryAdjustment() {}
    public InventoryAdjustment(Product product, Staff staff, int quantityChange, int quantityBefore, int quantityAfter, String reason) {
        this.id = UUID.randomUUID(); this.product = product; this.staff = staff; this.quantityChange = quantityChange;
        this.quantityBefore = quantityBefore; this.quantityAfter = quantityAfter; this.reason = reason; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public Product getProduct() { return product; }
    public Staff getStaff() { return staff; }
    public int getQuantityChange() { return quantityChange; }
    public int getQuantityBefore() { return quantityBefore; }
    public int getQuantityAfter() { return quantityAfter; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
