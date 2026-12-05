package com.example.backend.repository;

import com.example.backend.entity.CampaignTrigger;
import com.example.backend.entity.MarketingCampaign;
import com.example.backend.entity.NoticeStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MarketingCampaignRepository extends JpaRepository<MarketingCampaign, UUID> {

    /** Chiến dịch giảm giá đang chờ của một sản phẩm. */
    Optional<MarketingCampaign> findByTriggerAndProductIdAndStatus(CampaignTrigger trigger, UUID productId,
                                                                   NoticeStatus status);

    /** Chiến dịch đang chờ của trigger không gắn sản phẩm (giỏ hàng, lead nóng). */
    Optional<MarketingCampaign> findByTriggerAndProductIdIsNullAndStatus(CampaignTrigger trigger, NoticeStatus status);

    List<MarketingCampaign> findByTriggerAndStatus(CampaignTrigger trigger, NoticeStatus status);

    List<MarketingCampaign> findByStatusOrderByUpdatedAtDesc(NoticeStatus status, Pageable pageable);

    List<MarketingCampaign> findAllByOrderByUpdatedAtDesc(Pageable pageable);

    long countByStatus(NoticeStatus status);

    /** Khoá khi gửi / bỏ qua: hai staff bấm cùng lúc chỉ một người thực hiện. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from MarketingCampaign c where c.id = :id")
    Optional<MarketingCampaign> findForUpdate(@Param("id") UUID id);
}
