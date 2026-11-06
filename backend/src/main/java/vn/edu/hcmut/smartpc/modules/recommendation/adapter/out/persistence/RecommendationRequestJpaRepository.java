package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecommendationRequestJpaRepository extends JpaRepository<RecommendationRequestJpaEntity, UUID> {
}
