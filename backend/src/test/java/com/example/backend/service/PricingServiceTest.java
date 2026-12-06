package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.backend.dto.product.FlashSaleInfo;
import com.example.backend.entity.Category;
import com.example.backend.entity.FlashSale;
import com.example.backend.entity.FlashSaleItem;
import com.example.backend.entity.FlashSaleStatus;
import com.example.backend.entity.Product;
import com.example.backend.repository.FlashSaleItemRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PricingServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-12T08:00:00Z");
    private final FlashSaleItemRepository repo = mock(FlashSaleItemRepository.class);
    private final PricingService pricing = new PricingService(repo);
    private final Category category = new Category(UUID.randomUUID(), "CPU", "CPU");
    private final Product product = new Product(UUID.randomUUID(), "SKU", "CPU A", "B", null, 1_000_000L, 10, null, category);
    private final UUID customer = UUID.randomUUID();

    private FlashSaleItem liveItem(long salePrice, int quota, int limit) {
        FlashSale sale = new FlashSale(UUID.randomUUID(), "Sale", NOW.minusSeconds(3600), NOW.plusSeconds(3600), null, NOW);
        sale.setStatus(FlashSaleStatus.PUBLISHED, NOW);
        FlashSaleItem item = new FlashSaleItem(UUID.randomUUID(), sale, product, salePrice, quota, limit);
        when(repo.findLiveByProductIds(anyCollection(), eq(NOW))).thenReturn(List.of(item));
        return item;
    }

    private void used(FlashSaleItem item, long total, long byCustomer) {
        when(repo.sumUsed(anyCollection(), anyCollection(), eq(NOW))).thenReturn(List.of(row(item.getId(), total)));
        when(repo.sumUsedByCustomer(anyCollection(), eq(customer), anyCollection(), eq(NOW)))
                .thenReturn(byCustomer == 0 ? List.of() : List.of(row(item.getId(), byCustomer)));
    }

    private static FlashSaleItemRepository.UsedQuantity row(UUID id, long quantity) {
        return new FlashSaleItemRepository.UsedQuantity() {
            public UUID getItemId() { return id; }
            public Long getQuantity() { return quantity; }
        };
    }

    private PricingService.LineQuote quote(int quantity) {
        return pricing.quote(List.of(new PricingService.Line(product, quantity)), customer, NOW).getFirst();
    }

    @Test
    void noLiveSaleMeansRegularPrice() {
        when(repo.findLiveByProductIds(anyCollection(), eq(NOW))).thenReturn(List.of());
        var q = quote(1);
        assertEquals(1_000_000L, q.unitPrice());
        assertFalse(q.onSale());
        assertNull(q.flashSale());
        assertTrue(pricing.flashSales(List.of(product), NOW).isEmpty());
    }

    @Test
    void salePriceAppliesWithinQuotaAndLimit() {
        FlashSaleItem item = liveItem(750_000L, 5, 2);
        used(item, 3, 1);
        var q = quote(1);
        assertEquals(750_000L, q.unitPrice());
        assertSame(item, q.item());
        assertEquals(25, q.flashSale().discountPercent());
        assertEquals(2, q.flashSale().remaining());   // quota 5 - đã bán 3
        assertEquals(3, q.flashSale().sold());
    }

    @Test
    void notEnoughRemainingSlotsFallsBackToRegularPrice() {
        FlashSaleItem item = liveItem(750_000L, 5, 5);
        used(item, 4, 0);
        var q = quote(2);
        assertEquals(1_000_000L, q.unitPrice());
        assertNull(q.item());
        assertEquals(FlashSaleInfo.SOLD_OUT, q.flashSale().reason());
    }

    @Test
    void customerOverLimitFallsBackToRegularPrice() {
        FlashSaleItem item = liveItem(750_000L, 10, 1);
        used(item, 1, 1);
        var q = quote(1);
        assertEquals(1_000_000L, q.unitPrice());
        assertEquals(FlashSaleInfo.LIMIT_REACHED, q.flashSale().reason());
    }

    @Test
    void displayInfoMarksSoldOutWhenNoSlotLeft() {
        FlashSaleItem item = liveItem(750_000L, 3, 1);
        used(item, 3, 0);
        FlashSaleInfo info = pricing.flashSales(List.of(product), NOW).get(product.getId());
        assertEquals(FlashSaleInfo.SOLD_OUT, info.reason());
        assertEquals(0, info.remaining());
    }

    @Test
    void salePriceNotBelowRegularPriceIsIgnored() {
        liveItem(1_200_000L, 5, 1);
        var q = quote(1);
        assertEquals(1_000_000L, q.unitPrice());
        assertNull(q.flashSale());
    }
}
