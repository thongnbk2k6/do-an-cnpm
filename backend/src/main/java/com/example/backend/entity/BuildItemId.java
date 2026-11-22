package com.example.backend.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Khóa chính build_items (build_id, product_id). */
public class BuildItemId implements Serializable {
    private UUID build;
    private UUID product;

    public BuildItemId() {}
    public BuildItemId(UUID build, UUID product) { this.build = build; this.product = product; }

    @Override public boolean equals(Object o) {
        return o instanceof BuildItemId other && Objects.equals(build, other.build) && Objects.equals(product, other.product);
    }
    @Override public int hashCode() { return Objects.hash(build, product); }
}
