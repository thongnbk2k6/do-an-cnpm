// Order aggregate enforcing state transitions and cancellation rules
package vn.edu.hcmut.smartpc.modules.commerce.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Order {
    private UUID id;
    private String orderNumber;
    private UUID customerId;
    private OrderStatus status;
    private BigDecimal total;
    private String shippingAddress;
    private UUID promotionId;
    private OffsetDateTime createdAt;
    private OffsetDateTime reservedUntil;
    private List<OrderItem> items = new ArrayList<>();

    public Order() {}

    public Order(UUID id, String orderNumber, UUID customerId, OrderStatus status,
                 BigDecimal total, String shippingAddress, UUID promotionId,
                 OffsetDateTime createdAt, OffsetDateTime reservedUntil, List<OrderItem> items) {
        this.id = id;
        this.orderNumber = orderNumber;
        this.customerId = customerId;
        this.status = status;
        this.total = total;
        this.shippingAddress = shippingAddress;
        this.promotionId = promotionId;
        this.createdAt = createdAt;
        this.reservedUntil = reservedUntil;
        this.items = items != null ? items : new ArrayList<>();
    }

    public void transitionTo(OrderStatus nextStatus) {
        if (!OrderStateMachine.isValidTransition(this.status, nextStatus)) {
            throw new IllegalStateException("Invalid order state transition from " + this.status + " to " + nextStatus);
        }
        this.status = nextStatus;
    }

    public boolean canBeCancelledByCustomer() {
        return this.status == OrderStatus.PENDING_PAYMENT
            || this.status == OrderStatus.CONFIRMED
            || this.status == OrderStatus.PROCESSING
            || this.status == OrderStatus.ON_HOLD;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private String orderNumber;
        private UUID customerId;
        private OrderStatus status;
        private BigDecimal total;
        private String shippingAddress;
        private UUID promotionId;
        private OffsetDateTime createdAt;
        private OffsetDateTime reservedUntil;
        private List<OrderItem> items = new ArrayList<>();

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder orderNumber(String orderNumber) { this.orderNumber = orderNumber; return this; }
        public Builder customerId(UUID customerId) { this.customerId = customerId; return this; }
        public Builder status(OrderStatus status) { this.status = status; return this; }
        public Builder total(BigDecimal total) { this.total = total; return this; }
        public Builder shippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; return this; }
        public Builder promotionId(UUID promotionId) { this.promotionId = promotionId; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder reservedUntil(OffsetDateTime reservedUntil) { this.reservedUntil = reservedUntil; return this; }
        public Builder items(List<OrderItem> items) { this.items = items; return this; }

        public Order build() {
            return new Order(id, orderNumber, customerId, status, total,
                    shippingAddress, promotionId, createdAt, reservedUntil, items);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }
    public UUID getPromotionId() { return promotionId; }
    public void setPromotionId(UUID promotionId) { this.promotionId = promotionId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getReservedUntil() { return reservedUntil; }
    public void setReservedUntil(OffsetDateTime reservedUntil) { this.reservedUntil = reservedUntil; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
}