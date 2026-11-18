package com.example.backend.repository;

import com.example.backend.entity.BuildItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildItemRepository extends JpaRepository<BuildItem, UUID> {
    List<BuildItem> findByBuildId(UUID buildId);

    Optional<BuildItem> findByBuildIdAndProductId(UUID buildId, UUID productId);

    void deleteByBuildIdAndProductId(UUID buildId, UUID productId);
}
