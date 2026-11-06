package vn.edu.hcmut.smartpc.modules.recommendation.application.port.in;

import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.RequestRef;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationDetailView;

public interface GetRecommendationUseCase {

    RecommendationDetailView get(RequestRef ref);
}
