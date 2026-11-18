package com.example.backend.repository;
import com.example.backend.entity.InventoryAdjustment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface InventoryAdjustmentRepository extends JpaRepository<InventoryAdjustment, UUID> {}
