package vn.edu.hcmut.smartpc.modules.recommendation.application.port.in;

import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;

public final class RecommendationCommands {

    private RecommendationCommands() {
    }

    public enum Mode {
        PROMPT,
        GUIDED
    }

    public record StartRecommendationCommand(UUID requesterId, Mode mode, String prompt, Constraints guidedValues,
                                             String guestTokenHash) {
        public StartRecommendationCommand(UUID requesterId, Mode mode, String prompt, Constraints guidedValues) {
            this(requesterId, mode, prompt, guidedValues, null);
        }
    }

    public record ConstraintsCommand(UUID requestId, UUID requesterId, Constraints constraints, String guestTokenHash) {
        public ConstraintsCommand(UUID requestId, UUID requesterId, Constraints constraints) {
            this(requestId, requesterId, constraints, null);
        }
    }

    public record RequestRef(UUID requestId, UUID requesterId, String guestTokenHash) {
        public RequestRef(UUID requestId, UUID requesterId) {
            this(requestId, requesterId, null);
        }
    }
}
