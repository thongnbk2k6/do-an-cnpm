package com.example.backend.entity;

import jakarta.persistence.*;

/**
 * Quan hệ Has_value (Product N - N SpecDefinition, thuộc tính value).
 * category_id nằm trong khóa để DB ép spec phải thuộc cùng category với product.
 */
@Entity
@Table(name = "product_spec_values")
public class ProductSpecValue {
    @EmbeddedId
    private ProductSpecValueId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", insertable = false, updatable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(name = "category_id", referencedColumnName = "category_id", insertable = false, updatable = false),
            @JoinColumn(name = "spec_key", referencedColumnName = "spec_key", insertable = false, updatable = false)
    })
    private SpecDefinition definition;

    @Column(nullable = false, length = 500)
    private String value;

    protected ProductSpecValue() {}

    ProductSpecValue(Product product, SpecDefinition definition, Object rawValue) {
        if (!definition.getCategory().getId().equals(product.getCategory().getId())) {
            throw new IllegalArgumentException("Spec " + definition.getSpecKey() + " does not belong to the product category");
        }
        this.id = new ProductSpecValueId(product.getId(), definition.getCategory().getId(), definition.getSpecKey());
        this.product = product;
        this.definition = definition;
        setValue(rawValue);
    }

    public ProductSpecValueId getId() { return id; }
    public Product getProduct() { return product; }
    public SpecDefinition getDefinition() { return definition; }
    public String getSpecKey() { return id.getSpecKey(); }
    public String getRawValue() { return value; }

    /** Giá trị đã giải mã theo kiểu của SpecDefinition. */
    public Object getTypedValue() { return definition.getValueType().decode(value); }

    void setValue(Object rawValue) {
        String encoded = definition.getValueType().encode(rawValue);
        if (encoded.length() > 500) throw new IllegalArgumentException("Spec value is too long");
        this.value = encoded;
    }
}
