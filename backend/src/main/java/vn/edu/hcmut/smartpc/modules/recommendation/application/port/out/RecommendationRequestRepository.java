package vn.edu.hcmut.smartpc.modules.recommendation.application.port.out;

import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationRequest;

public interface RecommendationRequestRepository {

    Optional<RecommendationRequest> findById(UUID id);

    RecommendationRequest insert(RecommendationRequest request);

    RecommendationRequest save(RecommendationRequest request);
}
