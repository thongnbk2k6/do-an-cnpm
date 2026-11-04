// Immutable snapshot of a purchased product line within an order
package vn.edu.hcmut.smartpc.modules.commerce.domain;

import java.math.BigDecimal;
import java.util.UUID;

public class OrderItem {
    private UUID id;
    private Order order;
    private Integer lineNo;
    private UUID productId;
    private String sku;
    private String productName;
    private Integer quantity;
    private BigDecimal unitPrice;

    public OrderItem() {}

    public OrderItem(UUID id, Order order, Integer lineNo, UUID productId,
                     String sku, String productName, Integer quantity, BigDecimal unitPrice) {
        this.id = id;
        this.order = order;
        this.lineNo = lineNo;
        this.productId = productId;
        this.sku = sku;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public BigDecimal calculateLineTotal() {
        if (unitPrice == null || quantity == null) return BigDecimal.ZERO;
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private Order order;
        private Integer lineNo;
        private UUID productId;
        private String sku;
        private String productName;
        private Integer quantity;
        private BigDecimal unitPrice;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder order(Order order) { this.order = order; return this; }
        public Builder lineNo(Integer lineNo) { this.lineNo = lineNo; return this; }
        public Builder productId(UUID productId) { this.productId = productId; return this; }
        public Builder sku(String sku) { this.sku = sku; return this; }
        public Builder productName(String productName) { this.productName = productName; return this; }
        public Builder quantity(Integer quantity) { this.quantity = quantity; return this; }
        public Builder unitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; return this; }

        public OrderItem build() {
            return new OrderItem(id, order, lineNo, productId, sku, productName, quantity, unitPrice);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public Integer getLineNo() { return lineNo; }
    public void setLineNo(Integer lineNo) { this.lineNo = lineNo; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
}