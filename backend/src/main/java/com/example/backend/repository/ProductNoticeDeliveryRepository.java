package com.example.backend.repository;

import com.example.backend.entity.ProductNoticeDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductNoticeDeliveryRepository
        extends JpaRepository<ProductNoticeDelivery, ProductNoticeDelivery.Key> {
}
