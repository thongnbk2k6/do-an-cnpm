package com.example.backend.service;

import com.example.backend.entity.CustomerOrder;
import com.example.backend.entity.OrderItem;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.PaymentType;
import com.example.backend.entity.Product;
import com.example.backend.integration.sepay.SepayWire;
import com.example.backend.repository.CustomerOrderRepository;
import com.example.backend.repository.OrderItemRepository;
import com.example.backend.repository.PaymentRepository;
import com.example.backend.repository.PaymentReviewRepository;
import com.example.backend.repository.ProductRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SepayPaymentService {
    private static final Logger log = LoggerFactory.getLogger(SepayPaymentService.class);
    private static final Pattern INVOICE = Pattern.compile("SPB_[0-9a-f]{32}");
    private static final Pattern VND_AMOUNT = Pattern.compile("[0-9]{1,19}(\\.[0-9]{1,2})?");

    private final PaymentRepository payments;
    private final PaymentReviewRepository reviews;
    private final CustomerOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final ProductRepository products;
    private final EntityManager entityManager;
    private final Clock clock;

    public SepayPaymentService(PaymentRepository payments, PaymentReviewRepository reviews,
            CustomerOrderRepository orders, OrderItemRepository orderItems, ProductRepository products,
            EntityManager entityManager, Clock clock) {
        this.payments = payments;
        this.reviews = reviews;
        this.orders = orders;
        this.orderItems = orderItems;
        this.products = products;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public void applyCapture(SepayWire.Order eventOrder, SepayWire.Transaction transaction) {
        String reference = eventOrder.invoice();
        Optional<CustomerOrder> foundOrder = lockOrder(reference);
        if (foundOrder.isEmpty()) {
            return;
        }
        CustomerOrder order = foundOrder.get();
        entityManager.refresh(order, LockModeType.PESSIMISTIC_WRITE);
        Payment payment = payments.findByProviderReference(reference).orElseThrow();
        entityManager.refresh(payment);
        String transactionId = transaction.id();
        Long amount = exactVnd(transaction.amount());

        if (!matchesCapture(payment, eventOrder, transaction, amount)) {
            review(payment, "CAPTURE_MISMATCH", observationRef(transactionId), amount, clock.instant());
            return;
        }
        if (transactionId.equals(payment.getProviderTransactionId())
                && eventOrder.orderId().equals(payment.getProviderOrderId())) {
            return;
        }
        boolean providerOrderChanged = payment.getProviderOrderId() != null
                && !payment.getProviderOrderId().equals(eventOrder.orderId());
        if (providerOrderChanged || payment.getProviderTransactionId() != null
                || payments.findByProviderTransactionId(transactionId).isPresent()) {
            review(payment, "TRANSACTION_CONFLICT", transactionId, amount, clock.instant());
            return;
        }

        Instant reservedUntil = order.getReservedUntil();
        boolean pendingCandidate = order.getStatus() == OrderStatus.PENDING_PAYMENT
                && payment.getStatus() == PaymentStatus.PENDING && reservedUntil != null;
        Map<UUID, Integer> requested = new TreeMap<>();
        Map<UUID, Product> locked = new HashMap<>();
        if (pendingCandidate) {
            for (OrderItem line : orderItems.findByOrderId(order.getId())) {
                requested.merge(line.getProduct().getId(), line.getQuantity(), Math::addExact);
            }
            // Checkout and payment confirmation acquire product locks in the same UUID order.
            for (UUID productId : requested.keySet()) {
                Product product = products.findForUpdate(productId).orElseThrow();
                entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
                locked.put(productId, product);
            }
        }

        Instant now = clock.instant();
        boolean applied = pendingCandidate && reservedUntil.isAfter(now) && !requested.isEmpty()
                && requested.entrySet().stream()
                        .allMatch(entry -> locked.get(entry.getKey()).getQuantity() >= entry.getValue());
        payment.recordCapture(eventOrder.orderId(), transactionId, applied, now);

        if (applied) {
            requested.forEach((id, quantity) -> {
                Product product = locked.get(id);
                product.setQuantity(product.getQuantity() - quantity);
            });
            order.transitionTo(OrderStatus.CONFIRMED);
            return;
        }

        review(payment, "CAPTURE_NOT_APPLIED", transactionId, amount, now);
        payments.save(Payment.pendingRefund(payment, now));
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT
                && (pendingCandidate || reservedUntil == null || !reservedUntil.isAfter(now))) {
            order.transitionTo(OrderStatus.CANCELLED);
        }
    }

    @Transactional
    public void recordVoid(SepayWire.Order eventOrder, SepayWire.Transaction transaction) {
        String reference = eventOrder.invoice();
        if (lockOrder(reference).isEmpty()) {
            return;
        }
        Payment payment = payments.findByProviderReference(reference).orElseThrow();
        String transactionId = transaction == null ? null : transaction.id();
        Long amount = transaction == null ? null : exactVnd(transaction.amount());
        review(payment, "VOID_REQUIRES_REVIEW", observationRef(transactionId), amount, clock.instant());
    }

    private Optional<CustomerOrder> lockOrder(String reference) {
        if (reference == null || !INVOICE.matcher(reference).matches()) {
            return Optional.empty();
        }
        Optional<UUID> orderId = payments.findOrderIdByProviderReference(reference);
        if (orderId.isEmpty()) {
            log.warn("SePay notification for unknown invoice {}", reference);
            return Optional.empty();
        }
        return Optional.of(orders.findForUpdate(orderId.get()).orElseThrow());
    }

    private void review(Payment payment, String reason, String reference, Long amount, Instant now) {
        if (reviews.insertIfAbsent(payment.getId(), reason, reference, amount, now)) {
            log.warn("SePay payment {} requires review {}", payment.getId(), reason);
        }
    }

    private static boolean matchesCapture(Payment payment, SepayWire.Order order, SepayWire.Transaction transaction,
            Long amount) {
        Long expected = payment.getAmount();
        return payment.getType() == PaymentType.PAYMENT && "SEPAY".equals(payment.getMethod())
                && "CAPTURED".equals(order.status()) && "PAYMENT".equals(transaction.type())
                && "APPROVED".equals(transaction.status()) && "BANK_TRANSFER".equals(transaction.method())
                && "VND".equals(order.currency()) && "VND".equals(transaction.currency())
                && validId(order.orderId()) && validId(transaction.id())
                && expected.equals(exactVnd(order.amount())) && expected.equals(amount);
    }

    private static boolean validId(String id) {
        return id != null && !id.isBlank() && id.length() <= 128 && id.chars().noneMatch(Character::isISOControl);
    }

    private static String observationRef(String id) {
        return validId(id) ? id : "missing";
    }

    private static Long exactVnd(String amount) {
        if (amount == null || !VND_AMOUNT.matcher(amount).matches()) {
            return null;
        }
        try {
            return new BigDecimal(amount).longValueExact();
        } catch (ArithmeticException ex) {
            return null;
        }
    }
}
