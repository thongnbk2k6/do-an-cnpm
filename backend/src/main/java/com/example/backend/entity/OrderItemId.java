package com.example.backend.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Khóa chính order_items (order_id, line_no) của weak entity OrderItem. */
public class OrderItemId implements Serializable {
    private UUID order;
    private Integer lineNo;

    public OrderItemId() {}
    public OrderItemId(UUID order, Integer lineNo) { this.order = order; this.lineNo = lineNo; }

    @Override public boolean equals(Object o) {
        return o instanceof OrderItemId other && Objects.equals(order, other.order) && Objects.equals(lineNo, other.lineNo);
    }
    @Override public int hashCode() { return Objects.hash(order, lineNo); }
}
