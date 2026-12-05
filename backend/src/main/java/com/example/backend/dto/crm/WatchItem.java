package com.example.backend.dto.crm;

import java.time.Instant;
import java.util.UUID;

/** Một sản phẩm khách đang theo dõi: giá lúc theo dõi so với giá hiện tại. */
public record WatchItem(UUID productId, String name, String brand, String imageUrl,
                        long currentPrice, long watchedPrice, boolean inStock, boolean active, Instant watchedAt) {}
