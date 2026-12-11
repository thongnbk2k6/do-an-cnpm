package com.example.backend.service;

import com.example.backend.dto.order.PaymentReviewPageResponse;
import com.example.backend.dto.order.PaymentReviewResponse;
import com.example.backend.entity.AuditLog;
import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.PaymentType;
import com.example.backend.entity.Staff;
import com.example.backend.repository.AuditLogRepository;
import com.example.backend.repository.PaymentRepository;
import com.example.backend.repository.PaymentReviewRepository;
import com.example.backend.repository.StaffRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Thanh toán SePay cần xem lại (trả trễ, sai số tiền, giao dịch trùng, void).
 * Nhân viên chuyển khoản trả khách rồi ghi mã giao dịch (REFUNDED), hoặc ghi lý do không cần hoàn (NO_ACTION).
 */
@Service
public class PaymentReviewService {
    private final PaymentReviewRepository reviews;
    private final PaymentRepository payments;
    private final StaffRepository staff;
    private final AuditLogRepository audit;
    private final Clock clock;

    public PaymentReviewService(PaymentReviewRepository reviews, PaymentRepository payments, StaffRepository staff,
                                AuditLogRepository audit, Clock clock) {
        this.reviews = reviews;
        this.payments = payments;
        this.staff = staff;
        this.audit = audit;
        this.clock = clock;
    }

    /** status: OPEN (mặc định), RESOLVED hoặc ALL. */
    @Transactional(readOnly = true)
    public PaymentReviewPageResponse list(String status, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        Boolean open = switch (status == null ? "OPEN" : status) {
            case "OPEN" -> true;
            case "RESOLVED" -> false;
            case "ALL" -> null;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must be OPEN, RESOLVED or ALL");
        };
        return new PaymentReviewPageResponse(reviews.find(open, page, size), page, size, reviews.count(open));
    }

    @Transactional
    public PaymentReviewResponse resolve(UUID staffId, UUID reviewId, String action, String reference) {
        Staff actor = staff.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff account required"));
        UUID paymentId = reviews.lockOpen(reviewId).orElseThrow(() -> reviews.find(reviewId).isPresent()
                ? CartService.conflict("Payment review is already resolved")
                : new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment review not found"));
        String ref = reference.trim();
        Instant now = clock.instant();

        if ("REFUNDED".equals(action)) {
            if (ref.length() > 128) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refund reference is too long");
            if (payments.existsByRefundEvidenceRef(ref) || reviews.existsByRef(ref)) {
                throw CartService.conflict("Refund evidence reference is already used");
            }
            // Khoản trả trễ (CAPTURE_NOT_APPLIED) đã có khoản REFUND chờ xử lý; ghi nhận luôn chứng từ cho khoản đó.
            Optional<Payment> pendingRefund =
                    payments.findByOriginalPayment_IdAndTypeAndStatus(paymentId, PaymentType.REFUND, PaymentStatus.PENDING);
            pendingRefund.ifPresent(refund -> {
                refund.confirmRefund(ref, actor.getUser().getId(), now);
                try {
                    payments.saveAndFlush(refund);
                } catch (DataIntegrityViolationException ex) {
                    throw CartService.conflict("Refund evidence reference is already used");
                }
            });
        }
        reviews.markResolved(reviewId, action, ref, actor.getUser().getId(), now);
        audit.save(new AuditLog(actor.getUser(), "PAYMENT_REVIEW_" + action, "PAYMENT_REVIEW", reviewId.toString()));
        return reviews.find(reviewId).orElseThrow();
    }
}
