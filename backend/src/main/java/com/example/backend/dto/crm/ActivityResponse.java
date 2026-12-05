package com.example.backend.dto.crm;

import com.example.backend.entity.CrmEventType;
import java.time.Instant;
import java.util.UUID;

/** Một hành vi của khách (tracking từng khách). */
public record ActivityResponse(
        UUID productId,
        String productName,
        CrmEventType type,
        Integer dwellSeconds,
        Instant occurredAt) {}
