package vn.edu.hcmut.smartpc.modules.recommendation.application.port.in;

import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.ConstraintsCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationOutcomeView;

public interface RefineRecommendationUseCase {

    RecommendationOutcomeView refine(ConstraintsCommand command);
}
