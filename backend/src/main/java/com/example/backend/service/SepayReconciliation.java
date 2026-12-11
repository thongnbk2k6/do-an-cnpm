package com.example.backend.service;

import com.example.backend.dto.order.OrderResponse;
import com.example.backend.entity.OrderStatus;
import com.example.backend.integration.sepay.SepayRestClient;
import com.example.backend.integration.sepay.SepayWire;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SepayReconciliation {
    private final SepayAttempts attempts;
    private final SepayRestClient gateway;
    private final SepayPaymentService payments;
    private final OrderService orders;

    public SepayReconciliation(SepayAttempts attempts, SepayRestClient gateway, SepayPaymentService payments,
                               OrderService orders) {
        this.attempts = attempts;
        this.gateway = gateway;
        this.payments = payments;
        this.orders = orders;
    }

    public SepayAttempts.AttemptForm retry(UUID userId, UUID orderId, UUID previousPaymentId) {
        var attempt = attempts.snapshot(userId, orderId);
        attempts.requireCheckoutEnabled();
        if (!attempt.paymentId().equals(previousPaymentId)) {
            throw SepayAttempts.attemptChanged();
        }

        var lookup = gateway.find(attempt.reference());
        if (lookup.isEmpty()) {
            return attempts.issue(userId, attempt, null);
        }
        String closedOrderId = closeUnpaidInvoice(userId, attempt, lookup.get());
        return attempts.issue(userId, attempt, closedOrderId);
    }

    public OrderResponse cancelOrder(UUID userId, UUID orderId) {
        OrderResponse order = orders.get(userId, orderId);
        if (!"SEPAY".equals(order.paymentMethod())) {
            return orders.requestCancellation(userId, orderId);
        }
        if (order.status() == OrderStatus.CANCELLED) {
            return order;
        }
        if (order.status() != OrderStatus.PENDING_PAYMENT) {
            // Đơn đã thanh toán: gửi yêu cầu hủy như COD; nhân viên duyệt thì chuyển sang chờ hoàn tiền.
            return orders.requestCancellation(userId, orderId);
        }

        var attempt = attempts.snapshot(userId, orderId);
        var observed = gateway.find(attempt.reference()).orElseThrow(SepayReconciliation::unconfirmedClosure);
        String closedOrderId = closeUnpaidInvoice(userId, attempt, observed);
        attempts.cancel(userId, attempt, closedOrderId);
        return orders.get(userId, orderId);
    }

    private String closeUnpaidInvoice(UUID userId, SepayAttempts.Attempt attempt, SepayWire.Order observed) {
        if ("AUTHENTICATION_NOT_NEEDED".equals(observed.status())) {
            // Persist the invoice identity before the side effect. A later 404 cannot reopen it.
            attempts.rememberProviderOrder(userId, attempt, providerOrderId(observed));
            observed = gateway.closeAndRead(attempt.reference()).orElseThrow(SepayReconciliation::unconfirmedClosure);
        }
        if ("CAPTURED".equals(observed.status())) {
            applyCaptured(observed);
            throw CartService.conflict("SePay đã ghi nhận giao dịch. Vui lòng kiểm tra trạng thái đơn hàng.");
        }
        if ("CANCELLED".equals(observed.status()) || "CANCELED".equals(observed.status())) {
            return providerOrderId(observed);
        }
        throw unconfirmedClosure();
    }

    private void applyCaptured(SepayWire.Order order) {
        List<SepayWire.Transaction> transactions = order.transactions() == null ? List.of() : order.transactions();
        var approved = transactions.stream()
                .filter(transaction -> transaction != null && "PAYMENT".equals(transaction.type())
                        && "APPROVED".equals(transaction.status()))
                .toList();
        if (approved.size() != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Giao dịch SePay cần được đối soát.");
        }
        payments.applyCapture(order, approved.getFirst());
    }

    private static String providerOrderId(SepayWire.Order order) {
        String id = order.orderId();
        if (id == null || id.isBlank() || id.length() > 128 || id.chars().anyMatch(Character::isISOControl)) {
            throw unconfirmedClosure();
        }
        return id;
    }

    private static ResponseStatusException unconfirmedClosure() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "SePay chưa xác nhận đóng lần thanh toán. Vui lòng kiểm tra lại sau.");
    }
}
