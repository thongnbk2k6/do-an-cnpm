package com.example.backend.dto.crm;

import com.example.backend.entity.LifecycleStage;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Một dòng trong danh sách khách của màn hình CRM. */
public record CrmCustomerRow(
        UUID customerId,
        String fullName,
        String email,
        LifecycleStage stage,
        BigDecimal totalScore,
        ProductRef topProduct,      // sản phẩm khách quan tâm nhất, có thể null
        int orderCount,
        Instant lastActivityAt,
        StaffOption assignedStaff) {

    public record ProductRef(UUID id, String name) {}
}
