package com.example.backend.entity;

import jakarta.persistence.*;

/** Weak entity: định nghĩa một thông số của Category (quan hệ định danh Defines), khóa riêng phần spec_key. */
@Entity
@Table(name = "spec_definitions")
@IdClass(SpecDefinitionId.class)
public class SpecDefinition {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Id
    @Column(name = "spec_key", nullable = false, length = 60)
    private String specKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "value_type", nullable = false, length = 20)
    private SpecValueType valueType;

    @Column(length = 20)
    private String unit;

    @Column(name = "is_filterable", nullable = false)
    private boolean filterable;

    protected SpecDefinition() {}

    public SpecDefinition(Category category, String specKey, SpecValueType valueType, String unit, boolean filterable) {
        this.category = category;
        this.specKey = specKey;
        this.valueType = valueType;
        this.unit = unit;
        this.filterable = filterable;
    }

    public Category getCategory() { return category; }
    public String getSpecKey() { return specKey; }
    public SpecValueType getValueType() { return valueType; }
    public String getUnit() { return unit; }
    public boolean isFilterable() { return filterable; }
    public void setUnit(String unit) { this.unit = unit; }
    public void setFilterable(boolean filterable) { this.filterable = filterable; }
}
