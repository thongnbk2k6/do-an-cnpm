package com.example.backend.dto.order;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.integration.sepay.SepayCheckoutSigner;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
public record OrderResponse(UUID orderId, OrderStatus status, long total, String paymentMethod,
                            ShippingAddress shippingAddress, Instant createdAt, List<Item> items,
                            @JsonInclude(JsonInclude.Include.NON_NULL) Instant reservedUntil,
                            @JsonInclude(JsonInclude.Include.NON_NULL) PaymentView payment,
                            @JsonInclude(JsonInclude.Include.NON_NULL) SepayCheckoutSigner.Form checkout) {
    public record Item(UUID productId, String productName, long unitPrice, int quantity) {}

    public record PaymentView(UUID paymentId, PaymentStatus status, long amount, boolean appliedToOrder) {}
}
