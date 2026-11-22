package com.example.backend.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Khóa chính spec_definitions (category_id, spec_key) của weak entity SpecDefinition. */
public class SpecDefinitionId implements Serializable {
    private UUID category;
    private String specKey;

    public SpecDefinitionId() {}
    public SpecDefinitionId(UUID category, String specKey) { this.category = category; this.specKey = specKey; }

    @Override public boolean equals(Object o) {
        return o instanceof SpecDefinitionId other && Objects.equals(category, other.category) && Objects.equals(specKey, other.specKey);
    }
    @Override public int hashCode() { return Objects.hash(category, specKey); }
}
