// Lifecycle states of a customer order
package vn.edu.hcmut.smartpc.modules.commerce.domain;

public enum OrderStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    PROCESSING,
    ON_HOLD,
    CANCEL_REQUESTED,
    REFUND_PENDING,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    REFUNDED
}