package com.example.backend.dto.order;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
/** action REFUNDED: reference là mã giao dịch chuyển khoản trả khách (≤ 128); NO_ACTION: reference là ghi chú lý do. */
public record ResolvePaymentReviewRequest(@NotBlank @Pattern(regexp = "REFUNDED|NO_ACTION") String action,
                                          @NotBlank @Size(max = 255) String reference) {}
