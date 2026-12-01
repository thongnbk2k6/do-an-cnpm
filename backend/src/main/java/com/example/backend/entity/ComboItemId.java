package com.example.backend.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Khóa chính combo_items (combo_id, product_id). */
public class ComboItemId implements Serializable {
    private UUID combo;
    private UUID product;

    public ComboItemId() {}
    public ComboItemId(UUID combo, UUID product) { this.combo = combo; this.product = product; }

    @Override public boolean equals(Object o) {
        return o instanceof ComboItemId other && Objects.equals(combo, other.combo) && Objects.equals(product, other.product);
    }
    @Override public int hashCode() { return Objects.hash(combo, product); }
}
