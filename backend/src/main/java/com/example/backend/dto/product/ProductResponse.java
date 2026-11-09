package com.example.backend.dto.product;
import com.example.backend.entity.Product;
import java.util.Map;
import java.util.UUID;
public record ProductResponse(UUID id, String sku, String name, String brand, String description,
                              long price, int availableQuantity, String imageUrl, boolean active,
                              String category, Map<String, Object> specifications) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getBrand(), p.getDescription(),
                p.getPrice(), p.getQuantity(), p.getImageUrl(), p.isActive(), p.getCategory().getCode(), p.getSpecifications());
    }
}
