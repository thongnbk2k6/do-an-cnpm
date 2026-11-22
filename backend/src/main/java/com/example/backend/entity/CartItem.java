package com.example.backend.entity;
import jakarta.persistence.*;
/** Quan hệ Contains (Cart M - N Product, thuộc tính quantity). */
@Entity @Table(name = "cart_items") @IdClass(CartItemId.class)
public class CartItem {
    @Id @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "cart_id", nullable = false) private Cart cart;
    @Id @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
    @Column(nullable = false) private int quantity;
    protected CartItem() {}
    public CartItem(Cart cart, Product product, int quantity) { this.cart = cart; this.product = product; this.quantity = quantity; }
    public Cart getCart() { return cart; }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
