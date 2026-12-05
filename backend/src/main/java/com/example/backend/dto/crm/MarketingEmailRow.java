package com.example.backend.dto.crm;

import com.example.backend.entity.EmailStatus;
import java.time.Instant;
import java.util.UUID;

/** Email marketing / thông báo khách đã nhận (hồ sơ 360°). kind: RECOMMENDATION hoặc PRODUCT_NOTICE. */
public record MarketingEmailRow(UUID id, String kind, String subject, EmailStatus status,
                                Instant createdAt, Instant sentAt) {}
