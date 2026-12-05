package com.example.backend.service;

import com.example.backend.dto.crm.WatchItem;
import com.example.backend.dto.crm.WatchStatus;
import com.example.backend.entity.Product;
import com.example.backend.entity.ProductWatch;
import com.example.backend.repository.ProductRepository;
import com.example.backend.repository.ProductWatchRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Khách theo dõi sản phẩm (danh sách "cứng"): chỉ thay đổi khi chính khách bấm theo dõi / bỏ theo dõi.
 * Theo dõi = đồng ý nhận email thông báo về CHÍNH sản phẩm đó (giảm giá, có hàng, cập nhật).
 */
@Service
public class WatchService {
    private final ProductWatchRepository watches;
    private final ProductRepository products;

    public WatchService(ProductWatchRepository watches, ProductRepository products) {
        this.watches = watches;
        this.products = products;
    }

    /** Theo dõi (hoặc theo dõi lại). Trả về true nếu là lượt theo dõi MỚI (để ghi event WATCH). */
    @Transactional
    public boolean watch(UUID customerId, UUID productId) {
        Product product = products.findByIdAndActiveTrue(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        Instant now = Instant.now();
        ProductWatch existing = watches.findById(new ProductWatch.Key(customerId, productId)).orElse(null);
        if (existing == null) {
            watches.save(new ProductWatch(customerId, productId, product.getPrice(), now));
            return true;
        }
        if (existing.isActive()) return false;
        existing.rewatch(product.getPrice(), now);
        return true;
    }

    @Transactional
    public void unwatch(UUID customerId, UUID productId) {
        watches.findById(new ProductWatch.Key(customerId, productId)).ifPresent(w -> w.unwatch(Instant.now()));
    }

    @Transactional(readOnly = true)
    public WatchStatus status(UUID customerId, UUID productId) {
        return watches.findById(new ProductWatch.Key(customerId, productId))
                .filter(ProductWatch::isActive)
                .map(w -> new WatchStatus(productId, true, w.getWatchedAt()))
                .orElse(new WatchStatus(productId, false, null));
    }

    /** Sản phẩm đang theo dõi, kèm giá hiện tại để khách so với giá lúc theo dõi. */
    @Transactional(readOnly = true)
    public List<WatchItem> list(UUID customerId) {
        List<ProductWatch> active = watches.findByCustomerIdAndUnwatchedAtIsNullOrderByWatchedAtDesc(customerId);
        Map<UUID, Product> byId = products.findAllById(active.stream().map(ProductWatch::getProductId).toList())
                .stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        return active.stream()
                .filter(w -> byId.containsKey(w.getProductId()))
                .map(w -> {
                    Product p = byId.get(w.getProductId());
                    return new WatchItem(p.getId(), p.getName(), p.getBrand(), p.getImageUrl(), p.getPrice(),
                            w.getWatchedPrice(), p.getQuantity() > 0, p.isActive(), w.getWatchedAt());
                }).toList();
    }
}
