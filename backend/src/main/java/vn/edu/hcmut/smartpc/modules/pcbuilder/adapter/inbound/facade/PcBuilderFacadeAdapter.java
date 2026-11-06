package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.facade;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.PcBuilderFacade;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildDemandDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildLineItemDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.CartCompatibilityResultDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.IssueDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.ValidatedBuildDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AvailabilityIssue;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ComponentDemandUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ManageBuildUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ValidateCartCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessIssue;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;

// Triển khai PcBuilderFacade cung cấp dịch vụ cho các module ngoài (Commerce, Recommendation, Reporting).
@Component
public class PcBuilderFacadeAdapter implements PcBuilderFacade {

    private final ManageBuildUseCase manage;
    private final BuildEvaluationUseCase evaluation;
    private final ValidateCartCompatibilityUseCase cartCompatibility;
    private final ComponentDemandUseCase demand;

    public PcBuilderFacadeAdapter(ManageBuildUseCase manage,
                                  BuildEvaluationUseCase evaluation,
                                  ValidateCartCompatibilityUseCase cartCompatibility,
                                  ComponentDemandUseCase demand) {
        this.manage = Objects.requireNonNull(manage, "manage cannot be null");
        this.evaluation = Objects.requireNonNull(evaluation, "evaluation cannot be null");
        this.cartCompatibility = Objects.requireNonNull(cartCompatibility, "cartCompatibility cannot be null");
        this.demand = Objects.requireNonNull(demand, "demand cannot be null");
    }

    @Override
    public ValidatedBuildDto validateBuildForPurchase(UUID customerId, UUID buildId) {
        return toValidated(buildId, manage.validateForPurchase(customerId, buildId));
    }

    @Override
    public CartCompatibilityResultDto validateCartItemsCompatibility(List<BuildLineItemDto> items) {
        ValidateCartCompatibilityUseCase.CartCompatibilityView view = cartCompatibility.check(toLines(items));
        List<IssueDto> issues = new ArrayList<>();
        view.findings().forEach(finding -> issues.add(toIssue(finding)));
        return new CartCompatibilityResultDto(view.compatible(), issues);
    }

    @Override
    public ValidatedBuildDto evaluateCandidateBuild(List<BuildLineItemDto> items, Long targetBudgetVnd) {
        return toValidated(null, evaluation.evaluate(toLines(items), targetBudgetVnd));
    }

    @Override
    public List<BuildDemandDto> getTopSelectedComponents(Instant from, Instant to, int limit) {
        return demand.topSelected(from, to, limit).stream()
                .map(row -> new BuildDemandDto(row.productId(), row.category().name(), row.selectionCount()))
                .toList();
    }

    private static List<BuildLine> toLines(List<BuildLineItemDto> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream()
                .map(item -> new BuildLine(item.productId(), item.quantity()))
                .toList();
    }

    private static ValidatedBuildDto toValidated(UUID buildId, BuildEvaluationView view) {
        List<BuildLineItemDto> lines = view.lines().stream()
                .map(line -> new BuildLineItemDto(line.productId(), line.quantity()))
                .toList();
        List<IssueDto> issues = new ArrayList<>();
        view.compatibility().findings().forEach(finding -> issues.add(toIssue(finding)));
        view.completenessIssues().forEach(issue -> issues.add(toIssue(issue)));
        view.availabilityIssues().forEach(issue -> issues.add(toIssue(issue)));
        return new ValidatedBuildDto(buildId, view.complete(), view.valid(), view.fullyVerified(),
                view.totalPriceVnd(), view.budgetDifferenceVnd(), lines, issues);
    }

    private static IssueDto toIssue(Finding finding) {
        return new IssueDto(finding.kind().name(), finding.severity().name(), finding.ruleCode(),
                finding.productIds(), finding.message(), finding.suggestedAction());
    }

    private static IssueDto toIssue(CompletenessIssue issue) {
        return new IssueDto(issue.kind(), issue.severity().name(), issue.code(),
                issue.productIds(), issue.message(), issue.suggestedAction());
    }

    private static IssueDto toIssue(AvailabilityIssue issue) {
        return new IssueDto("AVAILABILITY", "WARNING", issue.reason(),
                List.of(issue.productId()), issue.message(), issue.suggestedAction());
    }
}
