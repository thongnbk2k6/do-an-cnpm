package com.example.backend.entity;

public enum OrderStatus {
    CONFIRMED,
    PROCESSING,
    ON_HOLD,
    CANCEL_REQUESTED,
    CANCELLED,
    PENDING_PAYMENT,
    REFUND_PENDING,
    REFUNDED
}
