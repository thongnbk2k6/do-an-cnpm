package com.example.backend.dto.crm;

import com.example.backend.entity.EmailStatus;
import com.example.backend.entity.RecipientStatus;
import com.example.backend.entity.SuppressReason;
import java.util.List;
import java.util.UUID;

/** Một khách trong chiến dịch: sản phẩm gợi ý, được gửi hay bị chặn (lý do), trạng thái email nếu đã gửi. */
public record CampaignRecipientRow(
        UUID customerId,
        String fullName,
        String email,
        RecipientStatus status,
        SuppressReason suppressReason,
        List<ProductBrief> products,
        EmailStatus emailStatus) {

    public record ProductBrief(UUID id, String name, long price, String imageUrl) {}
}
