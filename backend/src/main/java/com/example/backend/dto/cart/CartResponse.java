package com.example.backend.dto.cart;
import com.example.backend.dto.product.FlashSaleInfo;
import java.util.List;
import java.util.UUID;
/** price là giá thực tính (giá sale nếu dòng được áp flash sale); originalPrice là giá thường. */
public record CartResponse(List<Item> items, long total) {
    public record Item(UUID productId, String name, long price, int quantity, long subtotal, boolean available, int availableQuantity,
                       long originalPrice, FlashSaleInfo flashSale) {}
}
