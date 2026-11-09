package com.example.backend.repository;

import com.example.backend.entity.Combo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComboRepository extends JpaRepository<Combo, UUID> {
    List<Combo> findByActiveTrue();

    List<Combo> findByUseCaseIgnoreCaseAndActiveTrue(String useCase);

    Optional<Combo> findByIdAndActiveTrue(UUID id);
}
