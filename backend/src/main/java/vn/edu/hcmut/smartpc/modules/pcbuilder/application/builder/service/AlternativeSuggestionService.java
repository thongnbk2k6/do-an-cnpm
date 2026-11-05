package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.SuggestAlternativesUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.PCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildComposition;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildValidity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.LineSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.policy.BuildCompositionPolicy;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildCompletenessEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildCostCalculator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildValidityEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.SpecValues;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

// Nghiệp vụ gợi ý linh kiện thay thế cho cấu hình (API-27 và stateless).
public final class AlternativeSuggestionService implements SuggestAlternativesUseCase {

    private static final Comparator<Scored> RANKING = Comparator
            .comparingInt((Scored s) -> fitsBudget(s.view()) ? 0 : 1)
            .thenComparingInt(s -> s.view().fullyVerified() ? 0 : 1)
            .thenComparingLong(Scored::priceGap)
            .thenComparing(s -> s.view().productId().toString());

    private final PCBuildRepository builds;
    private final ProductCatalogPort catalog;
    private final CheckCompatibilityUseCase compatibility;
    private final BuildCompletenessEvaluator completeness;
    private final BuildValidityEvaluator validityEvaluator;

    public AlternativeSuggestionService(PCBuildRepository builds, ProductCatalogPort catalog,
                                        CheckCompatibilityUseCase compatibility,
                                        BuildCompletenessEvaluator completeness) {
        this(builds, catalog, compatibility, completeness, new BuildValidityEvaluator());
    }

    public AlternativeSuggestionService(PCBuildRepository builds, ProductCatalogPort catalog,
                                        CheckCompatibilityUseCase compatibility,
                                        BuildCompletenessEvaluator completeness,
                                        BuildValidityEvaluator validityEvaluator) {
        this.builds = Objects.requireNonNull(builds, "builds cannot be null");
        this.catalog = Objects.requireNonNull(catalog, "catalog cannot be null");
        this.compatibility = Objects.requireNonNull(compatibility, "compatibility cannot be null");
        this.completeness = Objects.requireNonNull(completeness, "completeness cannot be null");
        this.validityEvaluator = Objects.requireNonNull(validityEvaluator, "validityEvaluator cannot be null");
    }

    @Override
    public List<AlternativeView> forSavedBuild(UUID customerId, UUID buildId, UUID productId, int limit) {
        Objects.requireNonNull(customerId, "customerId cannot be null");
        Objects.requireNonNull(buildId, "buildId cannot be null");
        Objects.requireNonNull(productId, "productId cannot be null");
        requireLimit(limit);
        PCBuild build = builds.findByIdAndCustomerId(buildId, customerId)
                .orElseThrow(() -> new DomainException(BuildErrorCode.BUILD_NOT_FOUND,
                        "Build was not found.", Map.of("buildId", buildId)));
        if (build.findItem(productId).isEmpty()) {
            throw new DomainException(BuildErrorCode.BUILD_ITEM_NOT_FOUND,
                    "Product was not found in the build.", Map.of("productId", productId));
        }
        List<BuildLine> lines = build.items().stream()
                .map(item -> new BuildLine(item.productId(), item.quantity()))
                .toList();
        return rank(lines, productId, build.targetBudgetVnd(), limit);
    }

    @Override
    public List<AlternativeView> forCandidateBuild(List<BuildLine> lines, UUID replaceProductId,
                                                   Long targetBudgetVnd, int limit) {
        Objects.requireNonNull(lines, "lines cannot be null");
        Objects.requireNonNull(replaceProductId, "replaceProductId cannot be null");
        requireLimit(limit);
        requireBudget(targetBudgetVnd);
        BuildCompositionPolicy.requireWellFormed(lines.stream()
                .map(line -> new LineSpec(line.productId(), line.quantity()))
                .toList());
        boolean present = lines.stream().anyMatch(line -> line.productId().equals(replaceProductId));
        if (!present) {
            throw new DomainException(BuildErrorCode.VALIDATION_FAILED,
                    "Product to replace must be present in lines.", Map.of(),
                    List.of(new FieldIssue("replaceProductId", "Product to replace must be present in lines.")));
        }
        return rank(lines, replaceProductId, targetBudgetVnd, limit);
    }

    private List<AlternativeView> rank(List<BuildLine> lines, UUID replaceId, Long budgetVnd, int limit) {
        Map<UUID, ProductView> current = loadProducts(lines.stream().map(BuildLine::productId).toList());
        ProductView target = current.get(replaceId);
        int targetQuantity = lines.stream()
                .filter(line -> line.productId().equals(replaceId))
                .findFirst()
                .orElseThrow()
                .quantity();
        Set<UUID> inBuild = new HashSet<>(lines.stream().map(BuildLine::productId).toList());

        List<Scored> scored = new ArrayList<>();
        List<ProductView> candidates = catalog.findByCategory(target.category());
        for (ProductView candidate : candidates) {
            if (!candidate.active() || inBuild.contains(candidate.id())) {
                continue;
            }
            if (candidate.availableQuantity() < targetQuantity) {
                continue;
            }
            evaluateSubstitute(lines, replaceId, target, candidate, current, budgetVnd).ifPresent(scored::add);
        }
        scored.sort(RANKING);
        return scored.stream().limit(limit).map(Scored::view).toList();
    }

    private Optional<Scored> evaluateSubstitute(List<BuildLine> lines, UUID replaceId, ProductView target,
                                                ProductView candidate, Map<UUID, ProductView> current,
                                                Long budgetVnd) {
        List<BuildItem> items = new ArrayList<>();
        Map<UUID, Map<String, String>> specsById = new HashMap<>();
        Map<UUID, ProductView> productsById = new HashMap<>(current);
        productsById.put(candidate.id(), candidate);
        List<Long> lineTotals = new ArrayList<>();
        for (BuildLine line : lines) {
            ProductView product = line.productId().equals(replaceId) ? candidate : current.get(line.productId());
            items.add(new BuildItem(product.id(), product.category(), line.quantity()));
            specsById.put(product.id(), product.specs());
            lineTotals.add(BuildCostCalculator.lineTotal(product.unitPriceVnd(), line.quantity()));
        }
        BuildComposition composition = BuildComposition.of(items);
        CompletenessResult completenessResult = completeness.evaluate(composition, specsById);
        CompatibilityReport report = compatibility.check(snapshot(items, specsById, productsById));
        BuildValidity validity = validityEvaluator.evaluate(completenessResult, report);
        if (!validity.valid()) {
            return Optional.empty();
        }
        long total = BuildCostCalculator.total(lineTotals);
        AlternativeView view = new AlternativeView(candidate.id(), candidate.category(), candidate.name(),
                candidate.unitPriceVnd(), candidate.availableQuantity(), total,
                BuildCostCalculator.budgetDifference(budgetVnd, total), validity.fullyVerified());
        return Optional.of(new Scored(view, Math.abs(candidate.unitPriceVnd() - target.unitPriceVnd())));
    }

    private static BuildSnapshot snapshot(List<BuildItem> items, Map<UUID, Map<String, String>> specsById,
                                          Map<UUID, ProductView> productsById) {
        List<ComponentView> components = items.stream().map(item -> {
            ProductView product = productsById.get(item.productId());
            return new ComponentView(item.productId(), item.category(), product.name(), item.quantity(),
                    SpecValues.of(specsById.get(item.productId())));
        }).toList();
        return new BuildSnapshot(components);
    }

    private Map<UUID, ProductView> loadProducts(List<UUID> productIds) {
        Map<UUID, ProductView> result = new HashMap<>();
        catalog.findByIds(productIds).forEach(p -> result.put(p.id(), p));
        List<FieldIssue> issues = new ArrayList<>();
        for (int i = 0; i < productIds.size(); i++) {
            UUID id = productIds.get(i);
            if (!result.containsKey(id)) {
                issues.add(new FieldIssue("lines[" + i + "].productId", "Product was not found in the catalog."));
            }
        }
        if (!issues.isEmpty()) {
            throw new DomainException(BuildErrorCode.BUILD_PRODUCT_UNKNOWN,
                    "One or more products were not found in the catalog.", Map.of(), issues);
        }
        return result;
    }

    private static boolean fitsBudget(AlternativeView view) {
        return view.budgetDifferenceVnd() == null || view.budgetDifferenceVnd() >= 0;
    }

    private static void requireLimit(int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new DomainException(BuildErrorCode.VALIDATION_FAILED,
                    "Alternative limit must be between 1 and " + MAX_LIMIT + ".", Map.of(),
                    List.of(new FieldIssue("limit", "Value must be between 1 and " + MAX_LIMIT + ".")));
        }
    }

    private static void requireBudget(Long budgetVnd) {
        if (budgetVnd != null && budgetVnd < 0) {
            throw new DomainException(BuildErrorCode.VALIDATION_FAILED,
                    "Target budget cannot be negative.", Map.of(),
                    List.of(new FieldIssue("targetBudgetVnd", "Target budget cannot be negative.")));
        }
    }

    private record Scored(AlternativeView view, long priceGap) {
    }
}
