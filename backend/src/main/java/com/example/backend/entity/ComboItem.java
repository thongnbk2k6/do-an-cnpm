package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "combo_items", uniqueConstraints = @UniqueConstraint(
        name = "uk_combo_item_combo_product", columnNames = {"combo_id", "product_id"}))
public class ComboItem {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "combo_id", nullable = false)
    private Combo combo;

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
        this.id = UUID.randomUUID();
        this.combo = combo;
        this.product = product;
        this.quantity = quantity;
    }

    public UUID getId() { return id; }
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
