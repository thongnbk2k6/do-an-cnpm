package com.example.backend.dto.crm;

import com.example.backend.entity.NoticeStatus;
import com.example.backend.entity.NoticeType;
import java.time.Instant;
import java.util.UUID;

/** Một đề xuất thông báo trên màn hình CRM. watcherCount = số người đang theo dõi (= số sẽ nhận nếu gửi bây giờ). */
public record ProductNoticeResponse(
        UUID id,
        NoticeType type,
        NoticeStatus status,
        UUID productId,
        String productName,
        String productImageUrl,
        long currentPrice,
        Long oldPrice,
        Long newPrice,
        Integer oldStock,
        Integer newStock,
        String summary,
        String message,
        long watcherCount,
        Integer recipientCount,
        String decidedByName,
        Instant decidedAt,
        String decisionNote,
        Instant createdAt,
        Instant updatedAt) {}
