package com.example.backend.repository;

import com.example.backend.entity.CrmProfile;
import com.example.backend.entity.LifecycleStage;
import com.example.backend.entity.OrderStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CrmProfileRepository extends JpaRepository<CrmProfile, UUID> {

    /** Tạo hồ sơ LEAD cho khách mới đăng ký chưa có hồ sơ. */
    @Modifying
    @Query(value = """
            insert into crm_profiles (customer_id, lifecycle_stage, stage_changed_at, created_at)
            select user_id, 'LEAD', now(), now() from customers
            on conflict do nothing
            """, nativeQuery = true)
    int insertMissing();

    @Query("select p.customerId from CrmProfile p order by p.customerId")
    List<UUID> findAllIds();

    /**
     * Danh sách khách cho màn hình CRM. stage / assignee null = không lọc; q rỗng = không tìm.
     * Customer và User nối bằng id (CrmProfile chỉ giữ customerId).
     */
    @Query(value = """
            select p from CrmProfile p, Customer c join c.user u
            where c.id = p.customerId
              and (:stage is null or p.stage = :stage)
              and (:assignee is null or p.assignedStaffId = :assignee)
              and (:q = '' or lower(u.fullName) like :q or lower(u.email) like :q)
            order by p.lastActivityAt desc nulls last, u.fullName asc
            """,
            countQuery = """
            select count(p) from CrmProfile p, Customer c join c.user u
            where c.id = p.customerId
              and (:stage is null or p.stage = :stage)
              and (:assignee is null or p.assignedStaffId = :assignee)
              and (:q = '' or lower(u.fullName) like :q or lower(u.email) like :q)
            """)
    Page<CrmProfile> search(@Param("stage") LifecycleStage stage, @Param("assignee") UUID assignee,
                            @Param("q") String q, Pageable pageable);

    /** Phễu: số khách theo từng giai đoạn. */
    @Query("select p.stage as stage, count(p) as total from CrmProfile p group by p.stage")
    List<StageCount> countByStage();

    /** Lead nóng chưa ai phụ trách: nhắc nhân viên sales. */
    long countByStageAndAssignedStaffIdIsNull(LifecycleStage stage);

    /** Số đơn đã mua (giao xong / hoàn tất) và lần mua gần nhất, theo khách. */
    @Query("""
            select o.customer.id as customerId, count(o) as orders,
                   max(coalesce(o.completedAt, o.deliveredAt, o.createdAt)) as lastOrderAt
            from CustomerOrder o
            where o.customer.id in :customerIds and o.status in :statuses
            group by o.customer.id
            """)
    List<OrderStat> orderStats(@Param("customerIds") Collection<UUID> customerIds,
                               @Param("statuses") Collection<OrderStatus> statuses);

    /** Lần tương tác gần nhất (event tracking) theo khách. */
    @Query("""
            select e.customerId as customerId, max(e.occurredAt) as lastActivityAt
            from CrmEvent e
            where e.customerId in :customerIds
            group by e.customerId
            """)
    List<ActivityStat> activityStats(@Param("customerIds") Collection<UUID> customerIds);

    interface StageCount {
        LifecycleStage getStage();
        long getTotal();
    }

    interface OrderStat {
        UUID getCustomerId();
        long getOrders();
        Instant getLastOrderAt();
    }

    interface ActivityStat {
        UUID getCustomerId();
        Instant getLastActivityAt();
    }
}
