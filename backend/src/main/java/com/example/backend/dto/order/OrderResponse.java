package com.example.backend.dto.order;
import com.example.backend.entity.OrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
public record OrderResponse(UUID orderId, OrderStatus status, long total, String paymentMethod,
                            ShippingAddress shippingAddress, Instant createdAt, List<Item> items) {
    public record Item(UUID productId, String productName, long unitPrice, int quantity) {}
}
