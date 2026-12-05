package com.example.backend.dto.crm;

import java.util.UUID;

/** Một dòng trong bảng "sản phẩm được quan tâm nhiều nhất" (tracking tổng thể). */
public record TopProductResponse(
        int rank,
        UUID productId,
        String name,
        String brand,
        String imageUrl,
        long price,
        int stock,
        long visitors,      // số khách (trình duyệt) khác nhau
        long views,
        long engaged,
        long addToCart,
        long addToBuild,
        long watches,
        long score) {}
