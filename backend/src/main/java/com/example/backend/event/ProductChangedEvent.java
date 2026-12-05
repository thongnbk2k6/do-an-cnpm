package com.example.backend.event;

import java.util.List;
import java.util.UUID;

/**
 * Sản phẩm vừa được admin sửa (giá / tồn kho / thông tin). ProductService và AdminService chỉ phát sự kiện;
 * CRM (ProductNoticeService) nghe SAU KHI transaction commit để tạo đề xuất thông báo.
 * Giá trị null = trường đó không đổi trong lần sửa này.
 */
public record ProductChangedEvent(
        UUID productId,
        Long oldPrice, Long newPrice,
        Integer oldStock, Integer newStock,
        List<String> infoChanges) {

    public static ProductChangedEvent price(UUID productId, long oldPrice, long newPrice, List<String> infoChanges) {
        return new ProductChangedEvent(productId, oldPrice, newPrice, null, null, infoChanges);
    }

    public static ProductChangedEvent stock(UUID productId, int oldStock, int newStock) {
        return new ProductChangedEvent(productId, null, null, oldStock, newStock, List.of());
    }

    public boolean priceChanged() { return oldPrice != null && newPrice != null && !oldPrice.equals(newPrice); }
    public boolean stockChanged() { return oldStock != null && newStock != null && !oldStock.equals(newStock); }
    public boolean infoChanged() { return infoChanges != null && !infoChanges.isEmpty(); }
}
