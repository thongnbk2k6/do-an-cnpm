package com.example.backend.entity;

import jakarta.persistence.*;

/** Quan hệ Consists_of (Combo M - N Product, thuộc tính quantity). */
@Entity
@Table(name = "combo_items")
@IdClass(ComboItemId.class)
public class ComboItem {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "combo_id", nullable = false)
    private Combo combo;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    protected ComboItem() {}

    public ComboItem(Combo combo, Product product, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.combo = combo;
        this.product = product;
        this.quantity = quantity;
    }

    public Combo getCombo() { return combo; }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }

    public void setQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.quantity = quantity;
    }
}
