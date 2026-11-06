package vn.edu.hcmut.smartpc.modules.recommendation.application.port.in;

import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.StartRecommendationCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.StartRecommendationView;

public interface StartRecommendationUseCase {

    StartRecommendationView start(StartRecommendationCommand command);
}
