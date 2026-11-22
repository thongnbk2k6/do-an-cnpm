package com.example.backend.entity;

import jakarta.persistence.*;

/** Quan hệ Includes (PCBuild M - N Product, thuộc tính quantity). */
@Entity
@Table(name = "build_items")
@IdClass(BuildItemId.class)
public class BuildItem {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "build_id", nullable = false)
    private PCBuild build;

    @Id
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
        this.build = build;
        this.product = product;
        this.quantity = quantity;
    }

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
