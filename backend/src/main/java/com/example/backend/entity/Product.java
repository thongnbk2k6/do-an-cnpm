package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "products")
public class Product {
    @Id private UUID id;
    @Column(nullable = false, unique = true, length = 80) private String sku;
    @Column(nullable = false) private String name;
    @Column(nullable = false, length = 120) private String brand;
    @Column(columnDefinition = "text") private String description;
    @Column(nullable = false) private long price;
    @Column(nullable = false) private int quantity;
    @Column(name = "image_url", length = 2048) private String imageUrl;
    @Column(nullable = false) private boolean active;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false) private Category category;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb") private Map<String, Object> specifications;

    protected Product() {}
    public Product(UUID id, String sku, String name, String brand, String description, long price,
                   int quantity, String imageUrl, Category category, Map<String, Object> specifications) {
        this.id = id; this.sku = sku; this.name = name; this.brand = brand;
        this.description = description; this.price = price; this.quantity = quantity;
        this.imageUrl = imageUrl; this.category = category; this.specifications = specifications; this.active = true;
    }
    public UUID getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getBrand() { return brand; }
    public String getDescription() { return description; }
    public long getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public String getImageUrl() { return imageUrl; }
    public boolean isActive() { return active; }
    public Category getCategory() { return category; }
    public Map<String, Object> getSpecifications() { return specifications; }
    public void setName(String value) { name = value; }
    public void setBrand(String value) { brand = value; }
    public void setDescription(String value) { description = value; }
    public void setPrice(long value) { price = value; }
    public void setQuantity(int value) { quantity = value; }
    public void setImageUrl(String value) { imageUrl = value; }
    public void setCategory(Category value) { category = value; }
    public void setSpecifications(Map<String, Object> value) { specifications = value; }
    public void setActive(boolean value) { active = value; }
}
