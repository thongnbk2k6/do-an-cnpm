package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** Một sản phẩm trong chiến dịch: giá sale, số suất và giới hạn mỗi khách. Số suất đã bán được tính ra, không lưu. */
@Entity
@Table(name = "flash_sale_items")
public class FlashSaleItem {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "flash_sale_id", nullable = false)
    private FlashSale flashSale;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    @Column(name = "sale_price", nullable = false) private long salePrice;
    @Column(nullable = false) private int quota;
    @Column(name = "per_customer_limit", nullable = false) private int perCustomerLimit;

    protected FlashSaleItem() {}

    public FlashSaleItem(UUID id, FlashSale flashSale, Product product, long salePrice, int quota, int perCustomerLimit) {
        this.id = id; this.flashSale = flashSale; this.product = product;
        this.salePrice = salePrice; this.quota = quota; this.perCustomerLimit = perCustomerLimit;
    }

    public void update(long salePrice, int quota, int perCustomerLimit) {
        this.salePrice = salePrice; this.quota = quota; this.perCustomerLimit = perCustomerLimit;
    }

    public UUID getId() { return id; }
    public FlashSale getFlashSale() { return flashSale; }
    public Product getProduct() { return product; }
    public long getSalePrice() { return salePrice; }
    public int getQuota() { return quota; }
    public int getPerCustomerLimit() { return perCustomerLimit; }
}
