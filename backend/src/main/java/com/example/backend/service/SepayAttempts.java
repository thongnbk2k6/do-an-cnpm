package com.example.backend.service;

import com.example.backend.entity.CustomerOrder;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.PaymentType;
import com.example.backend.integration.sepay.SepayCheckoutSigner;
import com.example.backend.integration.sepay.SepayProperties;
import com.example.backend.repository.CustomerOrderRepository;
import com.example.backend.repository.PaymentRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SepayAttempts {
    private final CustomerOrderRepository orders;
    private final PaymentRepository payments;
    private final SepayProperties properties;
    private final SepayCheckoutSigner signer;
    private final Clock clock;
    private final EntityManager entityManager;

    public SepayAttempts(CustomerOrderRepository orders, PaymentRepository payments, SepayProperties properties,
                         SepayCheckoutSigner signer, Clock clock, EntityManager entityManager) {
        this.orders = orders;
        this.payments = payments;
        this.properties = properties;
        this.signer = signer;
        this.clock = clock;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public Attempt snapshot(UUID userId, UUID orderId) {
        CustomerOrder order = orders.findByIdAndCustomerId(orderId, userId).orElseThrow(SepayAttempts::notFound);
        requirePendingOrder(order, clock.instant());
        Payment payment = openPayment(orderId).orElseThrow(SepayAttempts::attemptChanged);
        return new Attempt(orderId, payment.getId(), payment.getProviderReference());
    }

    @Transactional
    public void rememberProviderOrder(UUID userId, Attempt expected, String providerOrderId) {
        var order = lockOwnedOrder(userId, expected.orderId());
        requirePendingOrder(order, clock.instant());
        noteProviderOrder(sameOpenPayment(expected), providerOrderId);
    }

    @Transactional
    public AttemptForm issue(UUID userId, Attempt expected, String closedProviderOrderId) {
        CustomerOrder order = lockOwnedOrder(userId, expected.orderId());
        Instant now = clock.instant();
        requirePendingOrder(order, now);
        requireCheckoutEnabled();

        Payment payment = sameOpenPayment(expected);
        if (closedProviderOrderId != null) {
            noteProviderOrder(payment, closedProviderOrderId);
            payment.markGatewayClosed(now);
            payments.flush();
            payment = payments.save(Payment.pendingSepay(order, now));
        } else if (payment.getProviderOrderId() != null) {
            throw CartService.conflict("Chưa xác minh được hóa đơn SePay đã phát hành.");
        }

        return new AttemptForm(payment.getId(), signer.sign(order, payment));
    }

    @Transactional
    public void cancel(UUID userId, Attempt expected, String closedProviderOrderId) {
        CustomerOrder order = lockOwnedOrder(userId, expected.orderId());
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return;
        }
        Instant now = clock.instant();
        requirePendingOrder(order, now);
        Payment payment = sameOpenPayment(expected);
        noteProviderOrder(payment, closedProviderOrderId);
        payment.markGatewayClosed(now);
        order.transitionTo(OrderStatus.CANCELLED);
    }

    @Transactional(readOnly = true)
    public List<UUID> expiredOrderIds() {
        return orders.findExpiredSepayOrderIds(OrderStatus.PENDING_PAYMENT, clock.instant(), PageRequest.of(0, 100));
    }

    @Transactional
    public void expire(UUID orderId) {
        orders.findForUpdate(orderId).ifPresent(order -> {
            Instant now = clock.instant();
            if ("SEPAY".equals(order.getPaymentMethod()) && order.getStatus() == OrderStatus.PENDING_PAYMENT
                    && order.getReservedUntil() != null && !order.getReservedUntil().isAfter(now)) {
                openPayment(orderId).ifPresent(payment -> payment.markExpired(now));
                order.transitionTo(OrderStatus.CANCELLED);
            }
        });
    }

    private CustomerOrder lockOwnedOrder(UUID userId, UUID orderId) {
        CustomerOrder order = orders.findOwnedForUpdate(orderId, userId).orElseThrow(SepayAttempts::notFound);
        entityManager.refresh(order, LockModeType.PESSIMISTIC_WRITE);
        return order;
    }

    private Optional<Payment> openPayment(UUID orderId) {
        return payments.findByOrder_IdAndTypeAndStatus(orderId, PaymentType.PAYMENT, PaymentStatus.PENDING);
    }

    private Payment sameOpenPayment(Attempt expected) {
        Payment payment = openPayment(expected.orderId())
                .filter(current -> current.getId().equals(expected.paymentId()))
                .orElseThrow(SepayAttempts::attemptChanged);
        entityManager.refresh(payment);
        return payment;
    }

    private static void noteProviderOrder(Payment payment, String providerOrderId) {
        if (payment.getProviderOrderId() != null && !payment.getProviderOrderId().equals(providerOrderId)) {
            throw CartService.conflict("Mã hóa đơn SePay đã thay đổi. Cửa hàng cần kiểm tra giao dịch.");
        }
        payment.noteProviderOrder(providerOrderId);
    }

    private static void requirePendingOrder(CustomerOrder order, Instant now) {
        if (!"SEPAY".equals(order.getPaymentMethod()) || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw CartService.conflict("Đơn hàng không còn chờ thanh toán.");
        }
        if (order.getReservedUntil() == null || !order.getReservedUntil().isAfter(now)) {
            throw CartService.conflict("Đơn hàng đã hết hạn thanh toán.");
        }
    }

    void requireCheckoutEnabled() {
        if (!properties.enabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SePay đang tạm thời không khả dụng.");
        }
    }

    static ResponseStatusException attemptChanged() {
        return CartService.conflict("Lần thanh toán đã thay đổi. Vui lòng tải lại đơn hàng.");
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng.");
    }

    public record Attempt(UUID orderId, UUID paymentId, String reference) {}
    public record AttemptForm(UUID paymentId, SepayCheckoutSigner.Form checkout) {}
}
