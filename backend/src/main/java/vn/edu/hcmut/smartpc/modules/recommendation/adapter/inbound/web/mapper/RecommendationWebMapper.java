package vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.mapper;

import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.shared.security.CurrentUser;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationRequests.ConfirmRecommendationRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationRequests.ConstraintsDto;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationRequests.StartRecommendationRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.BuildDto;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.DetailResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.GuidedFallbackResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.IssueDto;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.ItemDto;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.OutcomeFallbackResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.OutcomeResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.StartFallbackResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.StartResponse;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationResponses.ValidationDto;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.ConstraintsCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.RequestRef;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.StartRecommendationCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.GuidedFallbackView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationDetailView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationOutcomeView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.StartRecommendationView;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildEvaluation;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildIssue;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendedBuild;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationErrorCode;

public final class RecommendationWebMapper {

    private RecommendationWebMapper() {
    }

    public static UUID requesterId(CurrentUser user) {
        if (user != null && !user.hasRole("CUSTOMER")) {
            throw new DomainException(RecommendationErrorCode.RECOMMENDATION_FORBIDDEN,
                    "Bạn cần đăng nhập bằng tài khoản khách hàng.");
        }
        return user == null ? null : user.id();
    }

    public static StartRecommendationCommand toStartCommand(CurrentUser user, StartRecommendationRequest request,
                                                             String guestTokenHash) {
        Constraints guided = request.guidedValues() == null ? null : toConstraints(request.guidedValues());
        return new StartRecommendationCommand(requesterId(user), request.mode(), request.prompt(), guided, guestTokenHash);
    }

    public static ConstraintsCommand toConstraintsCommand(CurrentUser user, UUID requestId,
                                                          ConfirmRecommendationRequest request, String guestTokenHash) {
        Constraints constraints = request.constraints() == null ? null : toConstraints(request.constraints());
        return new ConstraintsCommand(requestId, requesterId(user), constraints, guestTokenHash);
    }

    public static RequestRef toRef(CurrentUser user, UUID requestId, String guestTokenHash) {
        return new RequestRef(requestId, requesterId(user), guestTokenHash);
    }

    public static Constraints toConstraints(ConstraintsDto dto) {
        return new Constraints(dto.budgetVnd(), dto.useCase(), dto.resolution(),
                dto.preferredBrands(), dto.priorities());
    }

    public static ConstraintsDto toConstraintsDto(Constraints constraints) {
        if (constraints == null) {
            return null;
        }
        return new ConstraintsDto(constraints.budgetVnd(), constraints.useCase(), constraints.resolution(),
                constraints.preferredBrands(), constraints.priorities());
    }

    public static StartResponse toStartResponse(StartRecommendationView view) {
        return new StartResponse(view.id(), view.status(), view.prompt(), toConstraintsDto(view.constraints()),
                view.missingCriticalConstraints());
    }

    public static StartFallbackResponse toStartFallbackResponse(StartRecommendationView view) {
        return new StartFallbackResponse(view.id(), view.status(), view.prompt(), toConstraintsDto(view.constraints()));
    }

    public static OutcomeResponse toOutcomeResponse(RecommendationOutcomeView view) {
        return new OutcomeResponse(view.requestId(), view.status(), toBuildDtos(view.builds()),
                view.repairIterations());
    }

    public static OutcomeFallbackResponse toOutcomeFallbackResponse(RecommendationOutcomeView view) {
        return new OutcomeFallbackResponse(view.requestId(), view.status(), toConstraintsDto(view.constraints()));
    }

    public static GuidedFallbackResponse toGuidedFallbackResponse(GuidedFallbackView view) {
        return new GuidedFallbackResponse(view.requestId(), view.status(), toConstraintsDto(view.prefill()),
                view.prompt());
    }

    public static DetailResponse toDetailResponse(RecommendationDetailView view) {
        return new DetailResponse(view.id(), view.status(), view.prompt(), toConstraintsDto(view.constraints()),
                toBuildDtos(view.builds()));
    }

    private static List<BuildDto> toBuildDtos(List<RecommendedBuild> builds) {
        if (builds == null) {
            return null;
        }
        return builds.stream().map(RecommendationWebMapper::toBuildDto).toList();
    }

    private static BuildDto toBuildDto(RecommendedBuild build) {
        BuildEvaluation evaluation = build.evaluation();
        List<ItemDto> items = build.items().stream()
                .map(item -> new ItemDto(item.category(), item.productId(), item.name(), item.quantity(),
                        item.unitPriceVnd()))
                .toList();
        List<IssueDto> issues = evaluation.issues().stream().map(RecommendationWebMapper::toIssueDto).toList();
        return new BuildDto(evaluation.totalPriceVnd(), evaluation.budgetDifferenceVnd(), build.explanation(), items,
                new ValidationDto(evaluation.complete(), evaluation.valid(), evaluation.fullyVerified(),
                        evaluation.withinBudget(), evaluation.available(), issues));
    }

    private static IssueDto toIssueDto(BuildIssue issue) {
        return new IssueDto(issue.kind(), issue.severity(), issue.code(), issue.productIds(), issue.message(),
                issue.suggestedAction());
    }
}
