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
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Flash sale phía khách: chiến dịch đang diễn ra. Quản lý chiến dịch (admin) thêm ở giai đoạn sau. */
@Service
public class FlashSaleService {
    private final FlashSaleRepository sales;
    private final FlashSaleItemRepository items;
    private final PricingService pricing;
    private final Clock clock;
    private final FlashSaleCache cache;

    public FlashSaleService(FlashSaleRepository sales, FlashSaleItemRepository items, PricingService pricing, Clock clock,
                            FlashSaleCache cache) {
        this.sales = sales; this.items = items; this.pricing = pricing; this.clock = clock; this.cache = cache;
    }

    /** Chiến dịch đang diễn ra, hoặc rỗng nếu không có. Sản phẩm còn suất xếp trước, hết suất xếp sau. */
    @Transactional(readOnly = true)
    public Optional<CurrentFlashSaleResponse> current() {
        Instant now = clock.instant();
        // Không đưa dữ liệu chưa commit của transaction ghi vào cache dùng chung.
        if (!TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            return sales.findLive(now).map(sale -> toResponse(sale, now));
        }
        var cached = cache.get(now);
        if (cached.isPresent()) return cached;
        String version = cache.version();
        var result = sales.findLive(now).map(sale -> toResponse(sale, now));
        result.ifPresent(sale -> cache.put(version, sale));
        return result;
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
