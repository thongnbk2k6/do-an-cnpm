package com.example.backend.repository;

import com.example.backend.entity.CrmProfile;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Truy vấn chỉ-đọc cho email gợi ý (giai đoạn 5): tìm khách theo trigger và dữ liệu cho bộ lọc chặn.
 * Gắn với CrmProfile chỉ vì Spring Data cần một entity; mọi câu đều là SQL thuần.
 */
public interface MarketingQueryRepository extends Repository<CrmProfile, UUID> {

    // ------------------------------------------------------------------ trigger

    /** ① Khách quan tâm sản phẩm (điểm ≥ ngưỡng) nhưng CHƯA theo dõi (người theo dõi đã có thông báo GĐ4). */
    @Query(value = """
            select i.customer_id
            from customer_product_interest i
            where i.product_id = :productId and i.score >= :minScore
              and not exists (select 1 from product_watches w
                              where w.customer_id = i.customer_id and w.product_id = i.product_id
                                and w.unwatched_at is null)
            order by i.score desc
            """, nativeQuery = true)
    List<UUID> interestedNonWatchers(@Param("productId") UUID productId, @Param("minScore") BigDecimal minScore);

    /** ② Giỏ hàng không thêm sản phẩm mới từ trước :before (sản phẩm mới nhất cũng đã cũ). */
    @Query(value = """
            select c.customer_id as customerId, ci.product_id as productId, ci.quantity as quantity,
                   max(ci.added_at) over (partition by c.customer_id) as lastAddedAt
            from carts c join cart_items ci on ci.cart_id = c.id
            where c.customer_id in (
                select c2.customer_id from carts c2 join cart_items ci2 on ci2.cart_id = c2.id
                group by c2.customer_id having max(ci2.added_at) < :before)
            order by c.customer_id, ci.added_at desc
            """, nativeQuery = true)
    List<CartLine> abandonedCartLines(@Param("before") Instant before);

    /** ③ Lead nóng chưa mua: giai đoạn ENGAGED và chưa có đơn đã giao. */
    @Query(value = "select customer_id from crm_profiles where lifecycle_stage = 'ENGAGED' and order_count = 0",
            nativeQuery = true)
    List<UUID> engagedLeads();

    /** Top sở thích của nhiều khách, điểm cao trước (lọc bớt ở Java). */
    @Query(value = """
            select customer_id as customerId, product_id as productId
            from (select customer_id, product_id,
                         row_number() over (partition by customer_id order by score desc, last_event_at desc) as rn
                  from customer_product_interest where customer_id in (:customerIds)) t
            where t.rn <= :perCustomer
            order by customer_id, rn
            """, nativeQuery = true)
    List<CustomerProduct> topInterests(@Param("customerIds") Collection<UUID> customerIds,
                                       @Param("perCustomer") int perCustomer);

    // ------------------------------------------------------------------ bộ lọc chặn

    /** Cặp (khách, sản phẩm) đã mua (đơn chưa huỷ / hoàn) → không gợi ý lại. */
    @Query(value = """
            select distinct o.customer_id as customerId, oi.product_id as productId
            from customer_orders o join order_items oi on oi.order_id = o.id
            where o.customer_id in (:customerIds) and oi.product_id in (:productIds)
              and o.status not in ('CANCELLED', 'REFUNDED', 'RETURNED')
            """, nativeQuery = true)
    List<CustomerProduct> purchased(@Param("customerIds") Collection<UUID> customerIds,
                                    @Param("productIds") Collection<UUID> productIds);

    /** Số email gợi ý (đang chờ gửi hoặc đã gửi) của mỗi khách trong 48 giờ và 7 ngày qua. */
    @Query(value = """
            select customer_id as customerId,
                   count(*) filter (where created_at >= :shortSince) as shortCount,
                   count(*) as longCount
            from email_outbox
            where kind = :kind and customer_id in (:customerIds) and created_at >= :longSince
              and status in ('PENDING', 'SENT')
            group by customer_id
            """, nativeQuery = true)
    List<RecentEmails> recentEmails(@Param("kind") String kind, @Param("customerIds") Collection<UUID> customerIds,
                                    @Param("shortSince") Instant shortSince, @Param("longSince") Instant longSince);

    /** Khoá chống trùng nào đã có trong hàng đợi email. */
    @Query(value = "select dedupe_key from email_outbox where dedupe_key in (:keys)", nativeQuery = true)
    List<String> existingDedupeKeys(@Param("keys") Collection<String> keys);

    interface CartLine {
        UUID getCustomerId();
        UUID getProductId();
        int getQuantity();
        Instant getLastAddedAt();
    }

    interface CustomerProduct {
        UUID getCustomerId();
        UUID getProductId();
    }

    interface RecentEmails {
        UUID getCustomerId();
        long getShortCount();
        long getLongCount();
    }
}
