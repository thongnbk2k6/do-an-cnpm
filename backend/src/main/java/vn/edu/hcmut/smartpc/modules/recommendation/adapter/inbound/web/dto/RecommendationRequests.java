package vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.Mode;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.UseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;

public final class RecommendationRequests {

    private RecommendationRequests() {
    }

    public record ConstraintsDto(
            @Min(1) @Max(1_000_000_000L) Long budgetVnd,
            UseCase useCase,
            @Size(max = 40) String resolution,
            @Size(max = 5) List<String> preferredBrands,
            @Size(max = 8) List<ProductCategory> priorities) {
    }

    public record StartRecommendationRequest(
            @NotNull Mode mode,
            @Size(min = 1, max = 2000) String prompt,
            @Valid ConstraintsDto guidedValues) {
    }

    public record ConfirmRecommendationRequest(@NotNull @Valid ConstraintsDto constraints) {
    }
}
