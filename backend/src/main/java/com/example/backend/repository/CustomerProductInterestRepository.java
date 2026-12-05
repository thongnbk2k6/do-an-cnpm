package com.example.backend.repository;

import com.example.backend.entity.CustomerProductInterest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerProductInterestRepository
        extends JpaRepository<CustomerProductInterest, CustomerProductInterest.Key> {

    /** Cộng điểm cho (khách, sản phẩm); chưa có dòng thì tạo. Một câu SQL nên an toàn khi nhiều request cùng lúc. */
    @Modifying
    @Query(value = """
            insert into customer_product_interest (customer_id, product_id, score, last_event_at, updated_at)
            values (:customerId, :productId, :points, :at, now())
            on conflict (customer_id, product_id) do update
               set score = customer_product_interest.score + excluded.score,
                   last_event_at = greatest(customer_product_interest.last_event_at, excluded.last_event_at),
                   updated_at = now()
            """, nativeQuery = true)
    int addPoints(@Param("customerId") UUID customerId, @Param("productId") UUID productId,
                  @Param("points") BigDecimal points, @Param("at") Instant at);

    /**
     * Khi khách đăng nhập: cộng điểm của các event ẩn danh (CHƯA gắn khách) của trình duyệt này.
     * Event cũ được giảm điểm như thể job đêm đã chạy: điểm × 0.9^(số ngày đã qua).
     * Hệ số điểm phải khớp CrmEventType.score(). Gọi TRƯỚC khi gắn customer_id cho các event.
     */
    @Modifying
    @Query(value = """
            insert into customer_product_interest (customer_id, product_id, score, last_event_at, updated_at)
            select :customerId, e.product_id,
                   round(sum(case e.event_type
                                when 'VIEWED' then 1 when 'ENGAGED' then 3
                                when 'ADD_TO_CART' then 5 when 'ADD_TO_BUILD' then 5 when 'WATCH' then 10
                                else 0 end
                             * power(:decay, floor(extract(epoch from (now() - e.occurred_at)) / 86400)))::numeric, 2),
                   max(e.occurred_at), now()
            from crm_events e
            where e.anonymous_id = :anonymousId and e.customer_id is null
            group by e.product_id
            on conflict (customer_id, product_id) do update
               set score = customer_product_interest.score + excluded.score,
                   last_event_at = greatest(customer_product_interest.last_event_at, excluded.last_event_at),
                   updated_at = now()
            """, nativeQuery = true)
    int addFromAnonymous(@Param("anonymousId") String anonymousId, @Param("customerId") UUID customerId,
                         @Param("decay") double decay);

    /** Job đêm: giảm điểm toàn bộ. */
    @Modifying
    @Query(value = "update customer_product_interest set score = round(score * :factor, 2), updated_at = now()",
            nativeQuery = true)
    int decayAll(@Param("factor") BigDecimal factor);

    /** Job đêm: bỏ các dòng điểm quá nhỏ cho bảng gọn. */
    @Modifying
    @Query("delete from CustomerProductInterest i where i.score < :min")
    int deleteBelow(@Param("min") BigDecimal min);

    /** Top sở thích của một khách. */
    List<CustomerProductInterest> findByCustomerIdOrderByScoreDesc(UUID customerId, Pageable pageable);

    /** Tổng điểm quan tâm theo khách. */
    @Query("""
            select i.customerId as customerId, sum(i.score) as total
            from CustomerProductInterest i
            where i.customerId in :customerIds
            group by i.customerId
            """)
    List<CustomerTotal> totals(@Param("customerIds") Collection<UUID> customerIds);

    /** Sản phẩm điểm cao nhất của mỗi khách (DISTINCT ON của PostgreSQL). */
    @Query(value = """
            select distinct on (customer_id) customer_id as customerId, product_id as productId
            from customer_product_interest
            where customer_id in (:customerIds)
            order by customer_id, score desc, last_event_at desc
            """, nativeQuery = true)
    List<TopInterest> topInterestPerCustomer(@Param("customerIds") Collection<UUID> customerIds);

    interface CustomerTotal {
        UUID getCustomerId();
        BigDecimal getTotal();
    }

    interface TopInterest {
        UUID getCustomerId();
        UUID getProductId();
    }
}
