package com.example.backend.dto.flashsale;

import com.example.backend.entity.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminSaleResponse(Summary campaign, String badgeText, String bannerTitle, String bannerSubtitle,
                                String bannerImageUrl, String themeColor, List<Item> items, List<String> warnings) {
    public enum Phase {
        DRAFT, SCHEDULED, LIVE, ENDED, CANCELLED;

        public static Phase of(FlashSale sale, Instant now) {
            return switch (sale.getStatus()) {
                case DRAFT -> DRAFT;
                case CANCELLED -> CANCELLED;
                case PUBLISHED -> now.isBefore(sale.getStartsAt()) ? SCHEDULED : sale.isLive(now) ? LIVE : ENDED;
            };
        }
    }

    public record Summary(UUID id, String name, Instant startsAt, Instant endsAt, FlashSaleStatus status,
                          Phase phase, long productCount, long quota, long sold, long held, long revenue, long orderCount) {}

    public record Item(UUID productId, String name, String sku, boolean active, long originalPrice, int stock,
                       long salePrice, int quota, int perCustomerLimit, long sold, long held, long revenue) {}
}
