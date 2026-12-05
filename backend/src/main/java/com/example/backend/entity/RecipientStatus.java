package com.example.backend.entity;

/** Trạng thái một khách trong chiến dịch gợi ý. */
public enum RecipientStatus {
    /** Đủ điều kiện, sẽ nhận email khi staff bấm gửi. */
    ELIGIBLE,
    /** Bị bộ lọc chặn (xem SuppressReason). */
    SUPPRESSED,
    /** Đã xếp email vào hàng đợi. */
    SENT
}
