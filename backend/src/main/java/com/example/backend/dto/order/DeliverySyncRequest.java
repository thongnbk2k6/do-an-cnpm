package com.example.backend.dto.order;

import jakarta.validation.constraints.NotNull;

/** API-71: một sự kiện giao hàng (nhân viên nhập tay; giai đoạn sau webhook API-82 dùng cùng tập sự kiện). */
public record DeliverySyncRequest(@NotNull Event event) {
    public enum Event {
        /** Shipper đã lấy hàng: READY_TO_SHIP → SHIPPING. */
        PICKED_UP,
        /** Giao thành công: SHIPPING → DELIVERED (COD ghi nhận đã thu tiền). */
        DELIVERED,
        /** Giao thất bại: SHIPPING → DELIVERY_FAILED. */
        FAILED,
        /** Giao lại: DELIVERY_FAILED → SHIPPING. */
        RETRY,
        /** Hàng hoàn đã về kho: DELIVERY_FAILED → RETURNED / REFUND_PENDING, cộng lại tồn kho. */
        RETURNED
    }
}
