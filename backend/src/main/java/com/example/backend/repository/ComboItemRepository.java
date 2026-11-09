package com.example.backend.repository;

import com.example.backend.entity.ComboItem;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComboItemRepository extends JpaRepository<ComboItem, UUID> {
    List<ComboItem> findByComboId(UUID comboId);
}
