package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(
        name = "build_items",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_build_item_build_product",
                columnNames = {"build_id", "product_id"}
        )
)
public class BuildItem {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "build_id", nullable = false)
    private PCBuild build;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    protected BuildItem() {}

    public BuildItem(PCBuild build, Product product, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.id = UUID.randomUUID();
        this.build = build;
        this.product = product;
        this.quantity = quantity;
    }

    public UUID getId() { return id; }
    public PCBuild getBuild() { return build; }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }

    public void setQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.quantity = quantity;
    }
}
