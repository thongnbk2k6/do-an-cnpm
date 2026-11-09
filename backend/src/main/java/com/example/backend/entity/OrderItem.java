package com.example.backend.entity;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name = "order_items")
public class OrderItem {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
    @Column(name = "product_name", nullable = false) private String productName;
    @Column(name = "unit_price", nullable = false) private long unitPrice;
    @Column(nullable = false) private int quantity;
    protected OrderItem() {}
    public OrderItem(CustomerOrder order, Product product, int quantity) {
        this.id = UUID.randomUUID(); this.order = order; this.product = product; this.productName = product.getName();
        this.unitPrice = product.getPrice(); this.quantity = quantity;
    }
    public Product getProduct() { return product; }
    public String getProductName() { return productName; }
    public long getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
