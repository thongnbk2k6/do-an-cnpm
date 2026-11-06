package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AlternativeEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AlternativeProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.SuggestAlternativesUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.PCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.LineSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.policy.BuildCompositionPolicy;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

/** One alternative-selection policy for guest requests and customer-owned saved builds. */
public final class AlternativeSuggestionService implements SuggestAlternativesUseCase {
    private static final int MAX_CANDIDATES_TO_EVALUATE = 100;

    private final PCBuildRepository builds;
    private final ProductCatalogPort catalog;
    private final BuildEvaluationService evaluation;

    public AlternativeSuggestionService(PCBuildRepository builds, ProductCatalogPort catalog,
                                        BuildEvaluationService evaluation) {
        this.builds = Objects.requireNonNull(builds, "builds");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.evaluation = Objects.requireNonNull(evaluation, "evaluation");
    }

    @Override
    public List<AlternativeEvaluationView> forSavedBuild(UUID customerId, UUID buildId, UUID productId, int limit) {
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(buildId, "buildId");
        Objects.requireNonNull(productId, "productId");
        requireLimit(limit);
        PCBuild build = builds.findByIdAndCustomerId(buildId, customerId)
                .orElseThrow(() -> new DomainException(BuildErrorCode.BUILD_NOT_FOUND,
                        "Không tìm thấy cấu hình máy tính.", Map.of("buildId", buildId)));
        if (build.findItem(productId).isEmpty()) {
            throw new DomainException(BuildErrorCode.BUILD_ITEM_NOT_FOUND,
                    "Không tìm thấy sản phẩm trong cấu hình máy tính.", Map.of("productId", productId));
        }
        List<BuildLine> lines = build.items().stream()
                .map(item -> new BuildLine(item.productId(), item.quantity())).toList();
        return forCandidateBuild(lines, productId, build.targetBudgetVnd(), limit);
    }

    @Override
    public List<AlternativeEvaluationView> forCandidateBuild(List<BuildLine> lines, UUID productId,
                                                            Long targetBudgetVnd, int limit) {
        Objects.requireNonNull(productId, "productId");
        requireLimit(limit);
        BuildEvaluationService.requireBudget(targetBudgetVnd);
        List<LineSpec> specs = BuildEvaluationService.toSpecs(lines);
        BuildCompositionPolicy.requireWellFormed(specs);
        Map<UUID, ProductView> products = evaluation.loadProducts(specs);
        List<BuildItem> items = BuildEvaluationService.resolveItems(specs, products);
        BuildCompositionPolicy.requireValid(items);

        int targetIndex = -1;
        for (int index = 0; index < specs.size(); index++) {
            if (specs.get(index).productId().equals(productId)) {
                targetIndex = index;
                break;
            }
        }
        if (targetIndex < 0) {
            throw new DomainException(BuildErrorCode.BUILD_ITEM_NOT_IN_REQUEST,
                    "Sản phẩm cần thay thế phải có trong cấu hình được gửi lên.", Map.of("productId", productId),
                    List.of(new FieldIssue("productId", "Sản phẩm không có trong danh sách linh kiện.")));
        }

        BuildItem target = items.get(targetIndex);
        Set<UUID> excludedIds = specs.stream().map(LineSpec::productId).collect(Collectors.toUnmodifiableSet());
        // The search pool is independent of the requested result count.
        List<ProductView> candidates = catalog.findAvailableAlternatives(target.category(), excludedIds,
                target.quantity(), MAX_CANDIDATES_TO_EVALUATE);
        Map<UUID, ProductView> resolved = new HashMap<>(products);
        List<AlternativeEvaluationView> alternatives = new ArrayList<>();
        for (ProductView candidate : candidates.stream().limit(MAX_CANDIDATES_TO_EVALUATE).toList()) {
            if (!candidate.active() || candidate.category() != target.category()
                    || excludedIds.contains(candidate.id()) || candidate.availableQuantity() < target.quantity()) {
                continue;
            }
            resolved.put(candidate.id(), candidate);
            List<LineSpec> replaced = new ArrayList<>(specs);
            replaced.set(targetIndex, new LineSpec(candidate.id(), target.quantity()));
            var result = evaluation.evaluateResolved(replaced, targetBudgetVnd, resolved);
            resolved.remove(candidate.id());
            // Completeness controls purchase eligibility, not replacement compatibility.
            if (!result.compatibility().hasBlocking()) {
                alternatives.add(new AlternativeEvaluationView(new AlternativeProductView(candidate.id(),
                        candidate.category(), candidate.name(), candidate.unitPriceVnd(), candidate.availableQuantity()),
                        result));
            }
        }
        return alternatives.stream().sorted(ranking(targetBudgetVnd)).limit(limit).toList();
    }

    private static Comparator<AlternativeEvaluationView> ranking(Long targetBudgetVnd) {
        Comparator<AlternativeEvaluationView> byPrice = Comparator
                .comparingLong((AlternativeEvaluationView value) -> value.evaluation().totalPriceVnd())
                .thenComparing(value -> value.product().id());
        if (targetBudgetVnd == null) {
            return byPrice;
        }
        return Comparator
                .comparing((AlternativeEvaluationView value) -> value.evaluation().totalPriceVnd() > targetBudgetVnd)
                .thenComparingLong(value -> Math.abs(targetBudgetVnd - value.evaluation().totalPriceVnd()))
                .thenComparing(byPrice);
    }

    private static void requireLimit(int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new DomainException(BuildErrorCode.BUILD_COMPOSITION_INVALID,
                    "Số sản phẩm thay thế phải nằm trong khoảng từ 1 đến " + MAX_LIMIT + ".");
        }
    }
}
