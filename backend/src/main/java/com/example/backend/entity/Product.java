package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Entity
@Table(name = "products")
public class Product {
    @Id private UUID id;
    @Column(nullable = false, unique = true, length = 80) private String sku;
    @Column(nullable = false) private String name;
    @Column(nullable = false, length = 120) private String brand;
    @Column(columnDefinition = "text") private String description;
    @Column(nullable = false) private long price;
    /** stock_quantity trong EERD. available_quantity là thuộc tính suy diễn, không lưu. */
    @Column(name = "stock_quantity", nullable = false) private int quantity;
    @Column(name = "image_url", length = 2048) private String imageUrl;
    @Column(name = "is_active", nullable = false) private boolean active;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false) private Category category;

    /** Quan hệ Has_value. */
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductSpecValue> specValues = new ArrayList<>();

    protected Product() {}

    public Product(UUID id, String sku, String name, String brand, String description, long price,
                   int quantity, String imageUrl, Category category) {
        this.id = id; this.sku = sku; this.name = name; this.brand = brand;
        this.description = description; this.price = price; this.quantity = quantity;
        this.imageUrl = imageUrl; this.category = category; this.active = true;
    }

    /**
     * Tạo product trong bộ nhớ với spec tự suy kiểu (dùng cho test và dữ liệu tạm).
     * Các SpecDefinition sinh ra không được lưu; khi lưu DB hãy dùng {@link #applySpecifications}.
     */
    public Product(UUID id, String sku, String name, String brand, String description, long price,
                   int quantity, String imageUrl, Category category, Map<String, Object> specifications) {
        this(id, sku, name, brand, description, price, quantity, imageUrl, category);
        if (specifications != null) {
            applySpecifications(specifications,
                    key -> new SpecDefinition(category, key, SpecValueType.infer(specifications.get(key)), null, false));
        }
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
    public List<ProductSpecValue> getSpecValues() { return Collections.unmodifiableList(specValues); }

    /** Thông số dạng key -> giá trị đã giải mã theo kiểu (Long/Double, Boolean, List, String). */
    public Map<String, Object> getSpecifications() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (ProductSpecValue value : specValues) result.put(value.getSpecKey(), value.getTypedValue());
        return result;
    }

    /**
     * Đồng bộ thông số với map cho trước: cập nhật tại chỗ key đã có, thêm key mới, xóa key không còn.
     * Cập nhật tại chỗ tránh việc Hibernate insert trước delete làm trùng khóa chính.
     * @param resolver trả SpecDefinition (thuộc category hiện tại) cho một spec key
     */
    public void applySpecifications(Map<String, Object> values, Function<String, SpecDefinition> resolver) {
        Set<String> keys = new HashSet<>(values.keySet());
        specValues.removeIf(existing -> !keys.contains(existing.getSpecKey()));
        Map<String, ProductSpecValue> current = new LinkedHashMap<>();
        for (ProductSpecValue existing : specValues) current.put(existing.getSpecKey(), existing);
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            ProductSpecValue existing = current.get(entry.getKey());
            if (existing != null) existing.setValue(entry.getValue());
            else specValues.add(new ProductSpecValue(this, resolver.apply(entry.getKey()), entry.getValue()));
        }
    }

    public void clearSpecifications() { specValues.clear(); }

    public void setName(String value) { name = value; }
    public void setBrand(String value) { brand = value; }
    public void setDescription(String value) { description = value; }
    public void setPrice(long value) { price = value; }
    public void setQuantity(int value) { quantity = value; }
    public void setImageUrl(String value) { imageUrl = value; }
    public void setActive(boolean value) { active = value; }

    /** Đổi category sẽ xóa toàn bộ thông số vì SpecDefinition phụ thuộc category. */
    public void setCategory(Category value) {
        if (category != null && value != null && !category.getId().equals(value.getId())) specValues.clear();
        category = value;
    }
}
