package com.example.backend.dto.product;

import java.time.Instant;
import java.util.UUID;

/**
 * Thông tin flash sale đang áp cho một sản phẩm (null nếu không có sale).
 * reason: null khi giá sale được áp; SOLD_OUT (hết suất) hoặc LIMIT_REACHED (khách đã mua đủ giới hạn)
 * khi sản phẩm có trong chiến dịch nhưng dòng này tính giá thường.
 */
public record FlashSaleInfo(UUID flashSaleId, UUID itemId, String campaignName, String badgeText,
                            long salePrice, long originalPrice, int discountPercent,
                            int quota, int sold, int remaining, int perCustomerLimit,
                            Instant endsAt, String reason) {
    public static final String SOLD_OUT = "SOLD_OUT";
    public static final String LIMIT_REACHED = "LIMIT_REACHED";

    public boolean applied() { return reason == null; }
}
