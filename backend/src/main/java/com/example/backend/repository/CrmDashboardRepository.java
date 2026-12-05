package com.example.backend.repository;

import com.example.backend.entity.CrmProfile;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Truy vấn chỉ-đọc cho dashboard CRM (giai đoạn 6). Mỗi khối một câu SQL tổng hợp. */
public interface CrmDashboardRepository extends Repository<CrmProfile, UUID> {

    /** Tổng khách + số khách đồng ý nhận email gợi ý. */
    @Query(value = """
            select count(*) as total, count(*) filter (where marketing_opt_in) as optedIn from crm_profiles
            """, nativeQuery = true)
    Audience audience();

    /** Số lượt theo dõi đang hoạt động + số khách đang theo dõi ít nhất một sản phẩm. */
    @Query(value = """
            select count(*) as watches, count(distinct customer_id) as watchers
            from product_watches where unwatched_at is null
            """, nativeQuery = true)
    WatchTotals watchTotals();

    /** Tracking theo ngày (theo giờ Việt Nam). Ngày không có event không trả về: Java điền 0. */
    @Query(value = """
            select to_char((occurred_at at time zone :zone)::date, 'YYYY-MM-DD') as day,
                   count(*) filter (where event_type = 'VIEWED')       as views,
                   count(*) filter (where event_type = 'ENGAGED')      as engaged,
                   count(*) filter (where event_type = 'ADD_TO_CART')  as addToCart,
                   count(*) filter (where event_type = 'ADD_TO_BUILD') as addToBuild,
                   count(*) filter (where event_type = 'WATCH')        as watches
            from crm_events
            where occurred_at >= :since
            group by 1 order by 1
            """, nativeQuery = true)
    List<DailyEvents> dailyEvents(@Param("since") Instant since, @Param("zone") String zone);

    /** Email marketing theo loại và trạng thái (email tạo trong kỳ). */
    @Query(value = """
            select kind,
                   count(*) filter (where status = 'PENDING')    as pending,
                   count(*) filter (where status = 'SENT')       as sent,
                   count(*) filter (where status = 'FAILED')     as failed,
                   count(*) filter (where status = 'SUPPRESSED') as suppressed
            from email_outbox
            where created_at >= :since and kind in ('RECOMMENDATION', 'PRODUCT_NOTICE')
            group by kind
            """, nativeQuery = true)
    List<EmailKindStats> emailStats(@Param("since") Instant since);

    /** Lượt khách bị chặn trong các chiến dịch gợi ý của kỳ, theo lý do. */
    @Query(value = """
            select suppress_reason as reason, count(*) as total
            from marketing_campaign_recipients
            where status = 'SUPPRESSED' and created_at >= :since
            group by suppress_reason order by total desc
            """, nativeQuery = true)
    List<ReasonCount> suppression(@Param("since") Instant since);

    /**
     * Chuyển đổi sau email: với mỗi email ĐÃ GỬI trong kỳ, trong :windowDays ngày sau đó khách có
     * quay lại xem / thêm giỏ / đặt hàng (bất kỳ sản phẩm nào) không. Đếm theo email, không theo khách.
     */
    @Query(value = """
            select e.kind as kind,
                   count(*) as emails,
                   count(*) filter (where exists (
                       select 1 from crm_events v
                       where v.customer_id = e.customer_id and v.occurred_at > e.sent_at
                         and v.occurred_at <= e.sent_at + make_interval(days => :windowDays))) as visited,
                   count(*) filter (where exists (
                       select 1 from crm_events v
                       where v.customer_id = e.customer_id and v.event_type = 'ADD_TO_CART' and v.occurred_at > e.sent_at
                         and v.occurred_at <= e.sent_at + make_interval(days => :windowDays))) as addedToCart,
                   count(*) filter (where exists (
                       select 1 from customer_orders o
                       where o.customer_id = e.customer_id and o.created_at > e.sent_at
                         and o.created_at <= e.sent_at + make_interval(days => :windowDays)
                         and o.status not in ('CANCELLED', 'REFUNDED', 'RETURNED'))) as ordered
            from email_outbox e
            where e.status = 'SENT' and e.sent_at >= :since and e.customer_id is not null
              and e.kind in ('RECOMMENDATION', 'PRODUCT_NOTICE')
            group by e.kind
            """, nativeQuery = true)
    List<ConversionStats> conversion(@Param("since") Instant since, @Param("windowDays") int windowDays);

    /** Sản phẩm có nhiều người theo dõi nhất (đang theo dõi). */
    @Query(value = """
            select p.id as productId, p.name as name, p.image_url as imageUrl, p.price as price,
                   p.stock_quantity as stock, count(*) as watchers, max(w.watched_price) as maxWatchedPrice
            from product_watches w join products p on p.id = w.product_id
            where w.unwatched_at is null
            group by p.id, p.name, p.image_url, p.price, p.stock_quantity
            order by watchers desc, p.name
            limit :limit
            """, nativeQuery = true)
    List<WatchedProduct> topWatched(@Param("limit") int limit);

    interface Audience { long getTotal(); long getOptedIn(); }
    interface WatchTotals { long getWatches(); long getWatchers(); }
    interface DailyEvents {
        String getDay(); long getViews(); long getEngaged(); long getAddToCart(); long getAddToBuild(); long getWatches();
    }
    interface EmailKindStats { String getKind(); long getPending(); long getSent(); long getFailed(); long getSuppressed(); }
    interface ReasonCount { String getReason(); long getTotal(); }
    interface ConversionStats { String getKind(); long getEmails(); long getVisited(); long getAddedToCart(); long getOrdered(); }
    interface WatchedProduct {
        UUID getProductId(); String getName(); String getImageUrl(); long getPrice(); int getStock();
        long getWatchers(); long getMaxWatchedPrice();
    }
}
