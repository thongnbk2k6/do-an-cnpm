package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.gateway;

import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.PcBuilderFacade;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.CandidateBuildRejectedException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildLineItemDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.IssueDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.ValidatedBuildDto;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.BuildEvaluationPort;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildEvaluation;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildIssue;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendedBuild;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateUnavailableException;

@Component
public class PcBuilderEvaluationAdapter implements BuildEvaluationPort {

    private final PcBuilderFacade pcBuilder;

    public PcBuilderEvaluationAdapter(PcBuilderFacade pcBuilder) {
        this.pcBuilder = Objects.requireNonNull(pcBuilder, "pcBuilder");
    }

    @Override
    public BuildEvaluation evaluate(List<CandidateLine> lines, long budgetVnd) {
        List<BuildLineItemDto> items = lines.stream()
                .map(line -> new BuildLineItemDto(line.productId(), line.quantity()))
                .toList();
        ValidatedBuildDto result;
        try {
            result = pcBuilder.evaluateCandidateBuild(items, budgetVnd);
        } catch (CandidateBuildRejectedException ex) {
            throw new CandidateUnavailableException("Candidate products changed or cannot be evaluated: " + ex.code(), ex);
        }
        List<BuildIssue> issues = result.issues() == null
                ? List.of()
                : result.issues().stream().map(PcBuilderEvaluationAdapter::toIssue).toList();
        return new BuildEvaluation(result.complete(), result.valid(), result.fullyVerified(),
                result.totalPriceVnd(), result.budgetDifferenceVnd(), issues,
                result.items().stream().map(item -> new RecommendedBuild.Item(
                        ProductCategory.valueOf(item.categoryCode()), item.productId(), item.productName(),
                        item.quantity(), item.unitPriceVnd())).toList());
    }

    private static BuildIssue toIssue(IssueDto issue) {
        return new BuildIssue(issue.kind(), issue.severity(), issue.code(), issue.productIds(),
                issue.message(), issue.suggestedAction());
    }
}
