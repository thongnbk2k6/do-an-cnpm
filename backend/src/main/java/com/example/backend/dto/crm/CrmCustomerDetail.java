package com.example.backend.dto.crm;

import com.example.backend.entity.LifecycleStage;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Hồ sơ 360° của một khách. */
public record CrmCustomerDetail(
        UUID customerId,
        String fullName,
        String email,
        String phone,
        LifecycleStage stage,
        Instant stageChangedAt,
        int orderCount,
        Instant lastOrderAt,
        Instant lastActivityAt,
        boolean marketingOptIn,
        Instant customerSince,
        StaffOption assignedStaff,
        BigDecimal totalScore,
        List<Interest> interests,
        List<ActivityResponse> recentActivity) {

    /** Một dòng trong bảng xếp hạng sở thích. */
    public record Interest(UUID productId, String name, String imageUrl, long price,
                           BigDecimal score, Instant lastEventAt) {}
}
