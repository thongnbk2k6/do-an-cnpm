package com.example.backend.repository;

import com.example.backend.entity.CrmEvent;
import com.example.backend.entity.CrmEventType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CrmEventRepository extends JpaRepository<CrmEvent, UUID> {

    /** Chống trùng: khách (theo anonymousId) đã có event loại này với sản phẩm này sau thời điểm `since` chưa. */
    boolean existsByAnonymousIdAndProductIdAndEventTypeAndOccurredAtAfter(
            String anonymousId, UUID productId, CrmEventType eventType, Instant since);

    /** Gộp lịch sử ẩn danh vào tài khoản khi khách đăng nhập. Trả về số event được gắn. */
    @Modifying
    @Query("""
            update CrmEvent e set e.customerId = :customerId
            where e.anonymousId = :anonymousId and e.customerId is null
            """)
    int attachToCustomer(@Param("anonymousId") String anonymousId, @Param("customerId") UUID customerId);

    /**
     * Tracking tổng thể: sản phẩm được quan tâm nhiều nhất từ `since` đến nay.
     * Điểm = tổng điểm từng event; hệ số phải khớp CrmEventType.score().
     */
    @Query("""
            select e.productId as productId,
                   count(distinct e.anonymousId) as visitors,
                   sum(case when e.eventType = com.example.backend.entity.CrmEventType.VIEWED then 1 else 0 end) as views,
                   sum(case when e.eventType = com.example.backend.entity.CrmEventType.ENGAGED then 1 else 0 end) as engaged,
                   sum(case when e.eventType = com.example.backend.entity.CrmEventType.ADD_TO_CART then 1 else 0 end) as addToCart,
                   sum(case when e.eventType = com.example.backend.entity.CrmEventType.ADD_TO_BUILD then 1 else 0 end) as addToBuild,
                   sum(case when e.eventType = com.example.backend.entity.CrmEventType.WATCH then 1 else 0 end) as watches,
                   sum(case e.eventType
                           when com.example.backend.entity.CrmEventType.VIEWED then 1
                           when com.example.backend.entity.CrmEventType.ENGAGED then 3
                           when com.example.backend.entity.CrmEventType.ADD_TO_CART then 5
                           when com.example.backend.entity.CrmEventType.ADD_TO_BUILD then 5
                           when com.example.backend.entity.CrmEventType.WATCH then 10
                           else 0 end) as score
            from CrmEvent e
            where e.occurredAt >= :since
            group by e.productId
            order by score desc, visitors desc
            """)
    List<ProductInterestStat> topProducts(@Param("since") Instant since, Pageable pageable);

    /** Tracking từng khách: các event gần nhất của một khách (mới nhất trước). */
    List<CrmEvent> findByCustomerIdOrderByOccurredAtDesc(UUID customerId, Pageable pageable);

    /** Kết quả của topProducts; Spring Data tự map theo alias trong câu select. */
    interface ProductInterestStat {
        UUID getProductId();
        long getVisitors();
        long getViews();
        long getEngaged();
        long getAddToCart();
        long getAddToBuild();
        long getWatches();
        long getScore();
    }
}
