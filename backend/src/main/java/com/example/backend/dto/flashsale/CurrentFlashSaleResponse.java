package com.example.backend.dto.flashsale;

import com.example.backend.dto.product.ProductResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Chiến dịch đang diễn ra cho trang chủ / header: thiết lập giao diện + sản phẩm (kèm flashSale trong từng sản phẩm). */
public record CurrentFlashSaleResponse(UUID id, String name, Instant startsAt, Instant endsAt,
                                       String badgeText, String bannerTitle, String bannerSubtitle,
                                       String bannerImageUrl, String themeColor,
                                       List<ProductResponse> products) {}
