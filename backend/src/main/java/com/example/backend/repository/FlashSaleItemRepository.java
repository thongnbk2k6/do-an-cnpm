package com.example.backend.repository;

import com.example.backend.entity.FlashSaleItem;
import com.example.backend.entity.OrderStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlashSaleItemRepository extends JpaRepository<FlashSaleItem, UUID> {
    interface CampaignSize {
        UUID getId();
        long getProductCount();
        long getQuota();
    }

    @Query("""
            select i.flashSale.id as id, count(i) as productCount, sum(i.quota) as quota
            from FlashSaleItem i where i.flashSale.id in :saleIds group by i.flashSale.id
            """)
    List<CampaignSize> sizes(Collection<UUID> saleIds);

    interface SalesTotals {
        UUID getId();
        long getSold();
        long getHeld();
        long getRevenue();
        long getOrderCount();
    }

    // sold gồm cả suất đang giữ như PricingService; doanh thu là giá trị dòng đơn chưa hủy/hoàn tiền.
    String TOTALS = """
            sum(case when o.status <> :pending or o.reservedUntil > :now then l.quantity else 0 end) as sold,
            sum(case when o.status = :pending and o.reservedUntil > :now then l.quantity else 0 end) as held,
            sum(l.unitPrice * l.quantity) as revenue, count(distinct o.id) as orderCount
            from OrderItem l join l.order o join l.flashSaleItem i
            where i.flashSale.id in :saleIds and o.status not in :released
            """;

    @Query("select i.flashSale.id as id, " + TOTALS + " group by i.flashSale.id")
    List<SalesTotals> campaignTotals(Collection<UUID> saleIds, OrderStatus pending, Instant now,
                                     Collection<OrderStatus> released);

    @Query("select i.id as id, " + TOTALS + " group by i.id")
    List<SalesTotals> itemTotals(Collection<UUID> saleIds, OrderStatus pending, Instant now,
                                 Collection<OrderStatus> released);

    /** Suất sale đang hiệu lực của các sản phẩm (chiến dịch đã công bố và đang trong giờ). */
    @Query("""
            select i from FlashSaleItem i join fetch i.flashSale s
            where i.product.id in :productIds
            and s.status = com.example.backend.entity.FlashSaleStatus.PUBLISHED
            and s.startsAt <= :now and s.endsAt > :now
            """)
    List<FlashSaleItem> findLiveByProductIds(@Param("productIds") Collection<UUID> productIds, @Param("now") Instant now);

    @Query("""
            select i from FlashSaleItem i join fetch i.product
            where i.flashSale.id = :flashSaleId
            order by i.product.name
            """)
    List<FlashSaleItem> findByFlashSaleId(@Param("flashSaleId") UUID flashSaleId);

    interface UsedQuantity {
        UUID getItemId();
        Long getQuantity();
    }

    /**
     * Số suất đã dùng của từng FlashSaleItem: đơn còn hiệu lực, gồm cả đơn SePay đang giữ chỗ.
     * Đơn đã hủy / hoàn tiền và đơn SePay quá hạn giữ chỗ không tính, nên suất tự được trả lại.
     */
    @Query("""
            select i.flashSaleItem.id as itemId, sum(i.quantity) as quantity
            from OrderItem i join i.order o
            where i.flashSaleItem.id in :itemIds
            and o.status not in :releasedStatuses
            and (o.status <> com.example.backend.entity.OrderStatus.PENDING_PAYMENT or o.reservedUntil > :now)
            group by i.flashSaleItem.id
            """)
    List<UsedQuantity> sumUsed(@Param("itemIds") Collection<UUID> itemIds,
                               @Param("releasedStatuses") Collection<OrderStatus> releasedStatuses,
                               @Param("now") Instant now);

    /** Như {@link #sumUsed} nhưng chỉ tính đơn của một khách (để kiểm tra giới hạn mỗi khách). */
    @Query("""
            select i.flashSaleItem.id as itemId, sum(i.quantity) as quantity
            from OrderItem i join i.order o
            where i.flashSaleItem.id in :itemIds
            and o.customer.id = :customerId
            and o.status not in :releasedStatuses
            and (o.status <> com.example.backend.entity.OrderStatus.PENDING_PAYMENT or o.reservedUntil > :now)
            group by i.flashSaleItem.id
            """)
    List<UsedQuantity> sumUsedByCustomer(@Param("itemIds") Collection<UUID> itemIds,
                                         @Param("customerId") UUID customerId,
                                         @Param("releasedStatuses") Collection<OrderStatus> releasedStatuses,
                                         @Param("now") Instant now);
}
