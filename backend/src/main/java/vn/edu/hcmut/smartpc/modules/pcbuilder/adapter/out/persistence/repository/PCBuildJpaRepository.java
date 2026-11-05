package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity.PCBuildJpaEntity;

public interface PCBuildJpaRepository extends JpaRepository<PCBuildJpaEntity, UUID> {
    Optional<PCBuildJpaEntity> findByIdAndCustomerId(UUID id, UUID customerId);
    Page<PCBuildJpaEntity> findByCustomerId(UUID customerId, Pageable pageable);
}
