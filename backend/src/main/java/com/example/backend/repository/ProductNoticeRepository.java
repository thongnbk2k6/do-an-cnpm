package com.example.backend.repository;

import com.example.backend.entity.NoticeStatus;
import com.example.backend.entity.NoticeType;
import com.example.backend.entity.ProductNotice;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductNoticeRepository extends JpaRepository<ProductNotice, UUID> {

    /** Đề xuất đang chờ của sản phẩm + loại (tối đa 1, nhờ unique index). */
    Optional<ProductNotice> findByProductIdAndTypeAndStatus(UUID productId, NoticeType type, NoticeStatus status);

    List<ProductNotice> findByStatusOrderByCreatedAtDesc(NoticeStatus status, Pageable pageable);

    List<ProductNotice> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(NoticeStatus status);

    /** Khoá dòng khi gửi: hai staff bấm cùng lúc chỉ một người gửi được. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from ProductNotice n where n.id = :id")
    Optional<ProductNotice> findForUpdate(@Param("id") UUID id);
}
