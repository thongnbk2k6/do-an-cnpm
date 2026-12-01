package com.example.backend.repository;

import com.example.backend.entity.Product;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findForUpdate(@Param("id") UUID id);
    boolean existsBySku(String sku);
    Optional<Product> findByIdAndActiveTrue(UUID id);
    Page<Product> findByQuantityLessThanEqual(int quantity, Pageable pageable);

    /** Toàn bộ sản phẩm AI được phép chọn: active và còn hàng (FR-AI-03, NFR-29). */
    @Query("select distinct p from Product p join fetch p.category left join fetch p.specValues v left join fetch v.definition"
            + " where p.active = true and p.quantity > 0")
    List<Product> findAllActiveInStock();
}
