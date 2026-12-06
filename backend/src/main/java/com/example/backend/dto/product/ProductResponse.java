package com.example.backend.dto.product;
import com.example.backend.entity.Product;
import java.util.Map;
import java.util.UUID;
/**
 * price luôn là giá thường (admin sửa giá dựa trên trường này); giá sale nằm trong flashSale (null nếu không có sale).
 */
public record ProductResponse(UUID id, String sku, String name, String brand, String description,
                              long price, int availableQuantity, String imageUrl, boolean active,
                              String category, Map<String, Object> specifications, FlashSaleInfo flashSale) {
    public static ProductResponse from(Product p) {
        return from(p, null);
    }

    public static ProductResponse from(Product p, FlashSaleInfo flashSale) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getBrand(), p.getDescription(),
                p.getPrice(), p.getQuantity(), p.getImageUrl(), p.isActive(), p.getCategory().getCode(), p.getSpecifications(),
                flashSale);
    }
}
