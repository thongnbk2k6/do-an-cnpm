package com.example.backend.repository;

import com.example.backend.entity.PCBuild;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PCBuildRepository extends JpaRepository<PCBuild, UUID> {
    List<PCBuild> findByCustomerId(UUID customerId);

    Optional<PCBuild> findByIdAndCustomerId(UUID id, UUID customerId);
}
