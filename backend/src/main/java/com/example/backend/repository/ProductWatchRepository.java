package com.example.backend.repository;

import com.example.backend.entity.ProductWatch;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductWatchRepository extends JpaRepository<ProductWatch, ProductWatch.Key> {

    /** Sản phẩm khách đang theo dõi, mới nhất trước. */
    List<ProductWatch> findByCustomerIdAndUnwatchedAtIsNullOrderByWatchedAtDesc(UUID customerId);

    /** Người đang theo dõi một sản phẩm, ai theo dõi sớm trước. */
    List<ProductWatch> findByProductIdAndUnwatchedAtIsNullOrderByWatchedAtAsc(UUID productId);

    long countByProductIdAndUnwatchedAtIsNull(UUID productId);

    /**
     * Có người theo dõi nào có giá lúc theo dõi ≥ minWatchedPrice không.
     * Service tính minWatchedPrice = giá mới ÷ (1 − ngưỡng), nên điều kiện này tương đương
     * "giá mới giảm ≥ ngưỡng so với giá lúc theo dõi" mà không phải nhân / chia trong SQL.
     */
    @Query("""
            select count(w) > 0 from ProductWatch w
            where w.productId = :productId and w.unwatchedAt is null
              and w.watchedPrice >= :minWatchedPrice
            """)
    boolean anyWatcherWatchedAtLeast(@Param("productId") UUID productId, @Param("minWatchedPrice") long minWatchedPrice);

    /** Số người đang theo dõi theo sản phẩm (cho danh sách đề xuất). */
    @Query("""
            select w.productId as productId, count(w) as total from ProductWatch w
            where w.unwatchedAt is null and w.productId in :productIds
            group by w.productId
            """)
    List<WatcherCount> countActiveByProduct(@Param("productIds") java.util.Collection<UUID> productIds);

    interface WatcherCount {
        UUID getProductId();
        long getTotal();
    }
}
