package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.FieldIssue;

public record RecommendationRequest(UUID id, UUID customerId, String guestTokenHash, String prompt, Constraints constraints,
                                    RecommendationStatus status, RecommendationResult result,
                                    long version, Instant createdAt, Instant updatedAt) {

    public static final int MAX_PROMPT_LENGTH = 2000;

    public RecommendationRequest {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (guestTokenHash != null && (customerId != null || !guestTokenHash.matches("[0-9a-f]{64}"))) {
            throw new IllegalArgumentException("Invalid guest ownership");
        }
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        boolean carriesResult = status == RecommendationStatus.COMPLETED
                || status == RecommendationStatus.NO_VALID_BUILD;
        if (carriesResult != (result != null)) {
            throw new IllegalArgumentException("Only COMPLETED and NO_VALID_BUILD states carry a result");
        }
    }

    public static RecommendationRequest fromExtracted(UUID id, UUID customerId, String prompt,
                                                      Constraints constraints, Instant now) {
        return new RecommendationRequest(id, customerId, null, validatePrompt(prompt), constraints,
                RecommendationStatus.NEEDS_CONFIRMATION, null, 0L, now, now);
    }

    public static RecommendationRequest fromGuided(UUID id, UUID customerId, Constraints constraints, Instant now) {
        return new RecommendationRequest(id, customerId, null, null, Objects.requireNonNull(constraints, "constraints"),
                RecommendationStatus.NEEDS_CONFIRMATION, null, 0L, now, now);
    }

    public static RecommendationRequest promptFallback(UUID id, UUID customerId, String prompt, Instant now) {
        return new RecommendationRequest(id, customerId, null, validatePrompt(prompt), null,
                RecommendationStatus.FALLBACK, null, 0L, now, now);
    }

    public static String validatePrompt(String raw) {
        String value = raw == null ? "" : raw.strip();
        if (value.isEmpty() || value.length() > MAX_PROMPT_LENGTH) {
            throw new DomainException(RecommendationErrorCode.RECOMMENDATION_INVALID_INPUT,
                    "Mô tả nhu cầu phải có từ 1 đến 2.000 ký tự.", Map.of(),
                    List.of(new FieldIssue("prompt", "Nội dung phải có từ 1 đến 2.000 ký tự.")));
        }
        return value;
    }

    public RecommendationRequest(UUID id, UUID customerId, String prompt, Constraints constraints,
                                 RecommendationStatus status, RecommendationResult result,
                                 long version, Instant createdAt, Instant updatedAt) {
        this(id, customerId, null, prompt, constraints, status, result, version, createdAt, updatedAt);
    }

    public RecommendationRequest withGuestTokenHash(String hash) {
        return new RecommendationRequest(id, customerId, hash, prompt, constraints, status, result,
                version, createdAt, updatedAt);
    }

    public boolean isAccessibleBy(UUID requesterId) {
        return isAccessibleBy(requesterId, null);
    }

    public boolean isAccessibleBy(UUID requesterId, String requesterGuestHash) {
        return customerId != null ? customerId.equals(requesterId)
                : guestTokenHash != null && guestTokenHash.equals(requesterGuestHash);
    }

    public void requireConfirmable(boolean refinement) {
        boolean allowed = refinement
                ? status == RecommendationStatus.COMPLETED || status == RecommendationStatus.NO_VALID_BUILD
                : status == RecommendationStatus.NEEDS_CONFIRMATION || status == RecommendationStatus.FALLBACK
                        || status == RecommendationStatus.COMPLETED
                        || status == RecommendationStatus.NO_VALID_BUILD;
        if (!allowed) {
            throw invalidState(refinement
                    ? "Cần có kết quả gợi ý trước khi yêu cầu điều chỉnh."
                    : "Không thể xác nhận tiêu chí cấu hình ở trạng thái " + status);
        }
    }

    public RecommendationRequest withResult(Constraints confirmed, RecommendationStatus outcome,
                                            RecommendationResult outcomeResult, Instant now) {
        if (outcome != RecommendationStatus.COMPLETED && outcome != RecommendationStatus.NO_VALID_BUILD) {
            throw new IllegalArgumentException("Result status must be COMPLETED or NO_VALID_BUILD");
        }
        return new RecommendationRequest(id, customerId, guestTokenHash, prompt, Objects.requireNonNull(confirmed, "confirmed"),
                outcome, Objects.requireNonNull(outcomeResult, "outcomeResult"), version, createdAt, now);
    }

    public RecommendationRequest withFallback(Constraints confirmed, Instant now) {
        return new RecommendationRequest(id, customerId, guestTokenHash, prompt, confirmed, RecommendationStatus.FALLBACK,
                null, version, createdAt, now);
    }

    public RecommendationRequest asGuidedFallback(Instant now) {
        if (status == RecommendationStatus.FALLBACK) {
            return this;
        }
        return withFallback(constraints, now);
    }

    public Constraints prefill() {
        return constraints == null ? Constraints.empty() : constraints;
    }

    public List<String> missingCriticalConstraints() {
        return prefill().missingCritical();
    }

    public List<RecommendedBuild> builds() {
        return result == null ? null : result.builds();
    }

    private static DomainException invalidState(String message) {
        return new DomainException(RecommendationErrorCode.RECOMMENDATION_INVALID_STATE, message, Map.of());
    }
}
