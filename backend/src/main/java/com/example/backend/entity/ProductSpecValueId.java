package com.example.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Khóa chính product_spec_values (product_id, category_id, spec_key). */
@Embeddable
public class ProductSpecValueId implements Serializable {
    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "category_id", nullable = false)
    private UUID categoryId;

    @Column(name = "spec_key", nullable = false, length = 60)
    private String specKey;

    protected ProductSpecValueId() {}

    public ProductSpecValueId(UUID productId, UUID categoryId, String specKey) {
        this.productId = productId;
        this.categoryId = categoryId;
        this.specKey = specKey;
    }

    public UUID getProductId() { return productId; }
    public UUID getCategoryId() { return categoryId; }
    public String getSpecKey() { return specKey; }

    @Override
    public boolean equals(Object o) {
        return o instanceof ProductSpecValueId other && Objects.equals(productId, other.productId)
                && Objects.equals(categoryId, other.categoryId) && Objects.equals(specKey, other.specKey);
    }

    @Override
    public int hashCode() { return Objects.hash(productId, categoryId, specKey); }
}
