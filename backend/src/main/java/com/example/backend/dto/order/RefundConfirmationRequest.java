package com.example.backend.dto.order;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
/** Mã giao dịch chuyển khoản hoàn tiền cho khách (chứng từ). */
public record RefundConfirmationRequest(@NotBlank @Size(max = 128) String evidenceRef) {}
