package com.example.backend.dto.crm;

import com.example.backend.entity.CampaignTrigger;
import com.example.backend.entity.NoticeStatus;
import java.time.Instant;
import java.util.UUID;

/** Một chiến dịch email gợi ý trên màn hình CRM. product* chỉ có với trigger giảm giá. */
public record CampaignResponse(
        UUID id,
        CampaignTrigger trigger,
        NoticeStatus status,
        UUID productId,
        String productName,
        String productImageUrl,
        Long currentPrice,
        Long oldPrice,
        Long newPrice,
        String summary,
        int eligibleCount,
        int suppressedCount,
        Integer sentCount,
        String message,
        String decidedByName,
        Instant decidedAt,
        String decisionNote,
        Instant createdAt,
        Instant updatedAt) {}
