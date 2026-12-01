package com.example.backend.entity;

public enum OrderStatus {
    CONFIRMED,
    PROCESSING,
    ON_HOLD,
    CANCEL_REQUESTED,
    CANCELLED,
    PENDING_PAYMENT,
    REFUND_PENDING,
    REFUNDED,
    /** Đã tạo vận đơn, đang đóng gói chờ shipper lấy hàng. Từ đây khách không hủy được. */
    READY_TO_SHIP,
    /** Shipper đã lấy hàng, đang giao. */
    SHIPPING,
    /** Giao không thành công; có thể giao lại hoặc hoàn hàng. */
    DELIVERY_FAILED,
    /** Đơn vị vận chuyển / nhân viên xác nhận đã giao. COD được ghi nhận đã thu tiền. */
    DELIVERED,
    /** Khách xác nhận đã nhận hàng, hoặc hệ thống tự hoàn tất sau thời hạn. Trạng thái cuối. */
    COMPLETED,
    /** Hàng hoàn về kho. Trạng thái cuối. */
    RETURNED
}
