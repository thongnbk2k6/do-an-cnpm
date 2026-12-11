package com.example.backend.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentType type;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false)
    private long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_payment_id")
    private Payment originalPayment;

    @Column(name = "provider_reference", length = 64)
    private String providerReference;

    @Column(name = "provider_order_id", length = 128)
    private String providerOrderId;

    @Column(name = "provider_transaction_id", length = 128)
    private String providerTransactionId;

    @Column(name = "provider_terminal_at")
    private Instant providerTerminalAt;

    @Column(name = "applied_to_order", nullable = false)
    private boolean appliedToOrder;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "refund_evidence_ref", length = 128)
    private String refundEvidenceRef;

    @Column(name = "refund_confirmed_by")
    private UUID refundConfirmedBy;

    protected Payment() {}

    public static Payment pendingSepay(CustomerOrder order, Instant now) {
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT
                || !"SEPAY".equals(order.getPaymentMethod())) {
            throw new IllegalArgumentException("Expected a pending SePay order");
        }

        Payment payment = new Payment();
        payment.id = UUID.randomUUID();
        payment.order = order;
        payment.type = PaymentType.PAYMENT;
        payment.method = "SEPAY";
        payment.amount = order.getTotal();
        payment.status = PaymentStatus.PENDING;
        payment.providerReference = "SPB_" + payment.id.toString().replace("-", "");
        payment.createdAt = Objects.requireNonNull(now, "createdAt");
        return payment;
    }

    public static Payment cashOnDelivery(CustomerOrder order, Instant now) {
        Payment payment = new Payment();
        payment.id = UUID.randomUUID();
        payment.order = order;
        payment.type = PaymentType.PAYMENT;
        payment.method = "COD";
        payment.amount = order.getTotal();
        payment.status = PaymentStatus.PENDING;
        payment.createdAt = Objects.requireNonNull(now, "createdAt");
        return payment;
    }

    public void recordCapture(String sepayOrderId, String transactionId, boolean applied, Instant now) {
        if (type != PaymentType.PAYMENT || !"SEPAY".equals(method) || providerTransactionId != null
                || (applied && status != PaymentStatus.PENDING)) {
            throw new IllegalStateException("Payment cannot record this capture");
        }
        Objects.requireNonNull(sepayOrderId, "providerOrderId");
        Objects.requireNonNull(transactionId, "providerTransactionId");
        Objects.requireNonNull(now, "completedAt");

        providerOrderId = sepayOrderId;
        providerTransactionId = transactionId;
        appliedToOrder = applied;
        status = PaymentStatus.SUCCESS;
        completedAt = now;
        providerTerminalAt = now;
    }

    public void noteProviderOrder(String sepayOrderId) {
        if (providerOrderId != null && !providerOrderId.equals(sepayOrderId)) {
            throw new IllegalStateException("Provider invoice identity changed");
        }
        providerOrderId = Objects.requireNonNull(sepayOrderId, "providerOrderId");
    }

    public void markGatewayClosed(Instant now) {
        finishPending(PaymentStatus.CANCELLED, now);
        providerTerminalAt = now;
    }

    public void markExpired(Instant now) {
        finishPending(PaymentStatus.EXPIRED, now);
    }

    /** Shipper giao thành công và đã thu tiền mặt: COD PENDING → SUCCESS. */
    public void markCodCollected(Instant now) {
        requireCod();
        finishPending(PaymentStatus.SUCCESS, now);
    }

    /** Hàng hoàn về, không thu được tiền: COD PENDING → CANCELLED. */
    public void cancelCod(Instant now) {
        requireCod();
        finishPending(PaymentStatus.CANCELLED, now);
    }

    /**
     * Nhân viên đã chuyển khoản trả khách: REFUND PENDING → SUCCESS.
     * SePay không hoàn tiền tự động nên mã giao dịch ngân hàng là chứng từ (unique trong DB).
     */
    public void confirmRefund(String evidenceRef, UUID staffUserId, Instant now) {
        if (type != PaymentType.REFUND || status != PaymentStatus.PENDING) {
            throw new IllegalStateException("Expected a pending refund");
        }
        refundEvidenceRef = Objects.requireNonNull(evidenceRef, "refundEvidenceRef");
        refundConfirmedBy = Objects.requireNonNull(staffUserId, "refundConfirmedBy");
        completedAt = Objects.requireNonNull(now, "completedAt");
        status = PaymentStatus.SUCCESS;
    }

    public String getRefundEvidenceRef() {
        return refundEvidenceRef;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    private void requireCod() {
        if (!"COD".equals(method)) throw new IllegalStateException("Expected a COD payment");
    }

    private void finishPending(PaymentStatus next, Instant now) {
        if (type != PaymentType.PAYMENT || status != PaymentStatus.PENDING) {
            throw new IllegalStateException("Expected an open payment attempt");
        }
        completedAt = Objects.requireNonNull(now, "completedAt");
        status = next;
    }

    public static Payment pendingRefund(Payment charge, Instant now) {
        if (charge.type != PaymentType.PAYMENT || !"SEPAY".equals(charge.method)
                || charge.status != PaymentStatus.SUCCESS || charge.providerTransactionId == null) {
            throw new IllegalArgumentException("Refund requires a captured SePay payment");
        }
        Payment refund = new Payment();
        refund.id = UUID.randomUUID();
        refund.order = charge.order;
        refund.type = PaymentType.REFUND;
        refund.method = charge.method;
        refund.amount = charge.amount;
        refund.status = PaymentStatus.PENDING;
        refund.originalPayment = charge;
        refund.createdAt = Objects.requireNonNull(now, "createdAt");
        return refund;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return order.getId();
    }

    public long getAmount() {
        return amount;
    }

    public PaymentType getType() {
        return type;
    }

    public String getMethod() {
        return method;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public String getProviderOrderId() {
        return providerOrderId;
    }

    public String getProviderTransactionId() {
        return providerTransactionId;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public boolean isAppliedToOrder() {
        return appliedToOrder;
    }
}
