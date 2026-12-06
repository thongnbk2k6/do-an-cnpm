package com.example.backend.entity;

/** Trạng thái lưu của chiến dịch. "Sắp diễn ra / đang diễn ra / đã kết thúc" suy ra từ thời gian. */
public enum FlashSaleStatus {
    /** Nháp: khách không thấy, sửa thoải mái. */
    DRAFT,
    /** Đã công bố: tự áp giá và giao diện trong khoảng starts_at..ends_at. */
    PUBLISHED,
    CANCELLED
}
