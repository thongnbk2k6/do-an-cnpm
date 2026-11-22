package com.example.backend.repository;

import com.example.backend.entity.ProductSpecValue;
import com.example.backend.entity.ProductSpecValueId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Thường thao tác qua Product.applySpecifications; repository này dùng cho truy vấn/lọc theo thông số. */
public interface ProductSpecValueRepository extends JpaRepository<ProductSpecValue, ProductSpecValueId> {
    List<ProductSpecValue> findByIdProductId(UUID productId);

    List<ProductSpecValue> findByIdCategoryIdAndIdSpecKeyAndValue(UUID categoryId, String specKey, String value);
}
