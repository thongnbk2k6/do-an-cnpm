package com.example.backend.repository;

import com.example.backend.entity.BuildItem;
import com.example.backend.entity.BuildItemId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildItemRepository extends JpaRepository<BuildItem, BuildItemId> {
    List<BuildItem> findByBuildId(UUID buildId);

    Optional<BuildItem> findByBuildIdAndProductId(UUID buildId, UUID productId);

    void deleteByBuildIdAndProductId(UUID buildId, UUID productId);
}
