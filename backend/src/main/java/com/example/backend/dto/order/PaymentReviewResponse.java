package com.example.backend.dto.order;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;
/**
 * Thanh toán SePay cần nhân viên xem lại. reason: CAPTURE_NOT_APPLIED (trả sau khi đơn hết hạn/đã hủy),
 * CAPTURE_MISMATCH, TRANSACTION_CONFLICT, VOID_REQUIRES_REVIEW. refundStatus là khoản hoàn hệ thống đã tạo (nếu có).
 */
public record PaymentReviewResponse(UUID id, UUID paymentId, UUID orderId, String reason, String observationRef,
                                    @JsonInclude(JsonInclude.Include.NON_NULL) Long observedAmount,
                                    long paymentAmount, String paymentStatus, String orderStatus,
                                    String recipientName, String phone,
                                    @JsonInclude(JsonInclude.Include.NON_NULL) String refundStatus,
                                    Instant createdAt,
                                    @JsonInclude(JsonInclude.Include.NON_NULL) String resolution,
                                    @JsonInclude(JsonInclude.Include.NON_NULL) String resolutionRef,
                                    @JsonInclude(JsonInclude.Include.NON_NULL) Instant resolvedAt) {}
