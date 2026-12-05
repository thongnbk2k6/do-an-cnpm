package com.example.backend.repository;

import com.example.backend.entity.CampaignRecipient;
import com.example.backend.entity.RecipientStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CampaignRecipientRepository extends JpaRepository<CampaignRecipient, CampaignRecipient.Key> {

    List<CampaignRecipient> findByCampaignIdOrderByStatusAscCreatedAtAsc(UUID campaignId);

    List<CampaignRecipient> findByCampaignIdAndStatus(UUID campaignId, RecipientStatus status);

    /** Quét lại chiến dịch đang chờ: ghi lại danh sách khách từ đầu. */
    @Modifying(flushAutomatically = true)
    @Query("delete from CampaignRecipient r where r.campaignId = :campaignId")
    int deleteByCampaign(@Param("campaignId") UUID campaignId);
}
