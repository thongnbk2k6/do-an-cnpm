package com.example.backend.dto.crm;

import com.example.backend.entity.LifecycleStage;
import java.util.Map;

/** Phễu vòng đời khách + số lead nóng chưa ai phụ trách. */
public record CrmOverviewResponse(
        Map<LifecycleStage, Long> stageCounts,
        long totalCustomers,
        long unassignedHotLeads,
        long pendingNotices,      // đề xuất thông báo sản phẩm đang chờ staff gửi
        long pendingCampaigns) {} // chiến dịch email gợi ý đang chờ staff gửi
