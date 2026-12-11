package com.example.backend.dto.order;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.Shipment;
import com.example.backend.integration.sepay.SepayCheckoutSigner;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
public record OrderResponse(UUID orderId, OrderStatus status, long total, String paymentMethod,
                            ShippingAddress shippingAddress, Instant createdAt, List<Item> items,
                            @JsonInclude(JsonInclude.Include.NON_NULL) Instant reservedUntil,
                            @JsonInclude(JsonInclude.Include.NON_NULL) PaymentView payment,
                            @JsonInclude(JsonInclude.Include.NON_NULL) SepayCheckoutSigner.Form checkout,
                            @JsonInclude(JsonInclude.Include.NON_NULL) ShipmentView shipment,
                            @JsonInclude(JsonInclude.Include.NON_NULL) Instant deliveredAt,
                            @JsonInclude(JsonInclude.Include.NON_NULL) Instant completedAt,
                            @JsonInclude(JsonInclude.Include.NON_NULL) RefundView refund) {
    public record Item(UUID productId, String productName, long unitPrice, int quantity) {}

    public record PaymentView(UUID paymentId, PaymentStatus status, long amount, boolean appliedToOrder) {}

    /** Khoản hoàn tiền SePay (null khi không có): PENDING = chờ chuyển khoản, SUCCESS = đã hoàn kèm mã giao dịch. */
    public record RefundView(UUID paymentId, PaymentStatus status, long amount,
                             @JsonInclude(JsonInclude.Include.NON_NULL) String evidenceRef,
                             @JsonInclude(JsonInclude.Include.NON_NULL) Instant completedAt) {
        public static RefundView of(Payment p) {
            return new RefundView(p.getId(), p.getStatus(), p.getAmount(), p.getRefundEvidenceRef(), p.getCompletedAt());
        }
    }

    /** Thông tin vận đơn; null khi đơn chưa được tạo vận đơn. */
    public record ShipmentView(String carrier, String trackingNumber, Shipment.Status status, int failedAttempts,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Instant shippedAt,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Instant deliveredAt,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Instant returnedAt) {
        public static ShipmentView of(Shipment s) {
            return new ShipmentView(s.getCarrier(), s.getTrackingNumber(), s.getStatus(), s.getFailedAttempts(),
                    s.getShippedAt(), s.getDeliveredAt(), s.getReturnedAt());
        }
    }
}
