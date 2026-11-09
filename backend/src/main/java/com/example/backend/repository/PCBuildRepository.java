package com.example.backend.repository;

import com.example.backend.entity.PCBuild;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PCBuildRepository extends JpaRepository<PCBuild, UUID> {
    List<PCBuild> findByUserId(UUID userId);

    Optional<PCBuild> findByIdAndUserId(UUID id, UUID userId);
}
