package com.example.backend.dto.crm;

import java.time.Instant;

/** Khách có đồng ý nhận email gợi ý & ưu đãi không (khác với email thông báo sản phẩm đang theo dõi). */
public record MarketingPreference(boolean marketingOptIn, Instant optInAt) {}
