package com.example.backend.service;

import com.example.backend.dto.flashsale.CurrentFlashSaleResponse;
import com.example.backend.dto.product.FlashSaleInfo;
import com.example.backend.dto.product.ProductResponse;
import com.example.backend.entity.FlashSale;
import com.example.backend.entity.FlashSaleItem;
import com.example.backend.entity.Product;
import com.example.backend.repository.FlashSaleItemRepository;
import com.example.backend.repository.FlashSaleRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Flash sale phía khách: chiến dịch đang diễn ra. Quản lý chiến dịch (admin) thêm ở giai đoạn sau. */
@Service
public class FlashSaleService {
    private final FlashSaleRepository sales;
    private final FlashSaleItemRepository items;
    private final PricingService pricing;
    private final Clock clock;

    public FlashSaleService(FlashSaleRepository sales, FlashSaleItemRepository items, PricingService pricing, Clock clock) {
        this.sales = sales; this.items = items; this.pricing = pricing; this.clock = clock;
    }

    /** Chiến dịch đang diễn ra, hoặc rỗng nếu không có. Sản phẩm còn suất xếp trước, hết suất xếp sau. */
    @Transactional(readOnly = true)
    public Optional<CurrentFlashSaleResponse> current() {
        Instant now = clock.instant();
        return sales.findLive(now).map(sale -> toResponse(sale, now));
    }

    private CurrentFlashSaleResponse toResponse(FlashSale sale, Instant now) {
        List<Product> products = items.findByFlashSaleId(sale.getId()).stream()
                .map(FlashSaleItem::getProduct).filter(Product::isActive).toList();
        Map<UUID, FlashSaleInfo> info = pricing.flashSales(products, now);
        List<ProductResponse> result = products.stream()
                .filter(p -> info.containsKey(p.getId()))
                .map(p -> ProductResponse.from(p, info.get(p.getId())))
                .sorted(Comparator.comparing((ProductResponse p) -> !p.flashSale().applied())
                        .thenComparing(p -> -p.flashSale().discountPercent()))
                .toList();
        return new CurrentFlashSaleResponse(sale.getId(), sale.getName(), sale.getStartsAt(), sale.getEndsAt(),
                sale.getBadgeText(), sale.getBannerTitle(), sale.getBannerSubtitle(), sale.getBannerImageUrl(),
                sale.getThemeColor(), result);
    }
}
