package vn.edu.hcmut.smartpc.modules.recommendation.application.port.in;

import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.RequestRef;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.GuidedFallbackView;

public interface GuidedFallbackUseCase {

    GuidedFallbackView fallback(RequestRef ref);
}
