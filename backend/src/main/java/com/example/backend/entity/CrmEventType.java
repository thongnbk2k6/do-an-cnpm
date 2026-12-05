package com.example.backend.entity;

/**
 * Loại hành vi của khách với một sản phẩm, kèm điểm quan tâm dùng cho bảng xếp hạng (giai đoạn 3).
 * Giá trị phải khớp CHECK crm_events_type_chk trong 014_crm_events.sql.
 */
public enum CrmEventType {
    VIEWED(1),        // mở trang chi tiết sản phẩm
    ENGAGED(3),       // xem thực ≥ 45 giây
    ADD_TO_CART(5),   // thêm vào giỏ
    ADD_TO_BUILD(5),  // thêm vào cấu hình PC
    WATCH(10);        // bấm "Theo dõi sản phẩm"

    private final int score;

    CrmEventType(int score) {
        this.score = score;
    }

    public int score() { return score; }
}
