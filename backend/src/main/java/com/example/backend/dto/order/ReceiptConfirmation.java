package com.example.backend.dto.order;

import java.time.Instant;
import java.util.UUID;

/** Thông báo cho admin: khách đã xác nhận nhận hàng của một đơn. */
public record ReceiptConfirmation(UUID orderId, String recipientName, long total, Instant confirmedAt) {}
