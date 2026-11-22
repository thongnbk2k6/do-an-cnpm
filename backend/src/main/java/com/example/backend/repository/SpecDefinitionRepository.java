package com.example.backend.repository;

import com.example.backend.entity.SpecDefinition;
import com.example.backend.entity.SpecDefinitionId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecDefinitionRepository extends JpaRepository<SpecDefinition, SpecDefinitionId> {
    List<SpecDefinition> findByCategoryId(UUID categoryId);
}
