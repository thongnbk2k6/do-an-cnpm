package com.example.backend.dto.admin;
import java.time.Instant;
import java.util.UUID;
public record InventoryAdjustmentResponse(UUID id, UUID productId, int change, int quantityBefore, int quantityAfter, String reason, Instant createdAt) {}
