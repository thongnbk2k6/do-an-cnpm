package com.example.backend.repository;

import com.example.backend.entity.FlashSale;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlashSaleRepository extends JpaRepository<FlashSale, UUID> {
    /** Chiến dịch đang diễn ra (DB bảo đảm các chiến dịch PUBLISHED không chồng giờ nên có tối đa 1). */
    @Query("""
            select s from FlashSale s
            where s.status = com.example.backend.entity.FlashSaleStatus.PUBLISHED
            and s.startsAt <= :now and s.endsAt > :now
            """)
    Optional<FlashSale> findLive(@Param("now") Instant now);
}
