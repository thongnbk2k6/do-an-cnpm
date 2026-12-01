package com.example.backend.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Khóa chính cart_items (cart_id, product_id). */
public class CartItemId implements Serializable {
    private UUID cart;
    private UUID product;

    public CartItemId() {}
    public CartItemId(UUID cart, UUID product) { this.cart = cart; this.product = product; }

    @Override public boolean equals(Object o) {
        return o instanceof CartItemId other && Objects.equals(cart, other.cart) && Objects.equals(product, other.product);
    }
    @Override public int hashCode() { return Objects.hash(cart, product); }
}
