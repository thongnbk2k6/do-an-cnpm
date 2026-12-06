package com.example.backend.entity;
import jakarta.persistence.*;
/**
 * Weak entity OrderItem (quan hệ định danh Has_line với Order), khóa riêng phần line_no.
 * Quan hệ Refers_to tới Product; product_name, sku, unit_price là ảnh chụp lúc đặt.
 */
@Entity @Table(name = "order_items") @IdClass(OrderItemId.class)
public class OrderItem {
    @Id @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @Id @Column(name = "line_no", nullable = false) private Integer lineNo;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false) private Product product;
    @Column(name = "product_name", nullable = false) private String productName;
    @Column(nullable = false, length = 80) private String sku;
    @Column(name = "unit_price", nullable = false) private long unitPrice;
    @Column(nullable = false) private int quantity;
    /** Suất flash sale đã dùng cho dòng này; null = mua giá thường. Dùng để đếm số suất đã bán. */
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "flash_sale_item_id") private FlashSaleItem flashSaleItem;
    protected OrderItem() {}
    public OrderItem(CustomerOrder order, int lineNo, Product product, int quantity) {
        this(order, lineNo, product, quantity, product.getPrice(), null);
    }
    /** unitPrice là giá thực tính (giá sale nếu có flashSaleItem), chụp lại lúc đặt. */
    public OrderItem(CustomerOrder order, int lineNo, Product product, int quantity, long unitPrice, FlashSaleItem flashSaleItem) {
        if (lineNo < 1) throw new IllegalArgumentException("Line number must be positive");
        this.order = order; this.lineNo = lineNo; this.product = product; this.productName = product.getName();
        this.sku = product.getSku(); this.unitPrice = unitPrice; this.quantity = quantity;
        this.flashSaleItem = flashSaleItem;
    }
    public CustomerOrder getOrder() { return order; }
    public int getLineNo() { return lineNo; }
    public Product getProduct() { return product; }
    public String getProductName() { return productName; }
    public String getSku() { return sku; }
    public long getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public FlashSaleItem getFlashSaleItem() { return flashSaleItem; }
}
