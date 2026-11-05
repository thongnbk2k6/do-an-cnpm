package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AlternativeEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AlternativeProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AvailabilityIssue;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.LineEvaluation;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildComposition;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.LineSpec;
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

public final class BuildEvaluationService implements BuildEvaluationUseCase {

    private static final int MAX_ALTERNATIVES = 20;
    private static final int MAX_CANDIDATES_TO_EVALUATE = 100;

    private final ProductCatalogPort catalog;
    private final CheckCompatibilityUseCase compatibility;
    private final BuildCompletenessEvaluator completeness;
    private final BuildValidityEvaluator validity;

    public BuildEvaluationService(ProductCatalogPort catalog, CheckCompatibilityUseCase compatibility,
                                  BuildCompletenessEvaluator completeness, BuildValidityEvaluator validity) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.compatibility = Objects.requireNonNull(compatibility, "compatibility");
        this.completeness = Objects.requireNonNull(completeness, "completeness");
        this.validity = Objects.requireNonNull(validity, "validity");
    }

    @Override
    public BuildEvaluationView evaluate(List<BuildLine> lines, Long targetBudgetVnd) {
        requireBudget(targetBudgetVnd);
        List<LineSpec> specs = toSpecs(lines);
        BuildCompositionPolicy.requireWellFormed(specs);
        return evaluateResolved(specs, targetBudgetVnd, loadProducts(specs));
    }

    @Override
    public List<AlternativeEvaluationView> alternatives(List<BuildLine> lines, UUID productId,
                                                        Long targetBudgetVnd, int limit) {
        requireBudget(targetBudgetVnd);
        if (limit < 1 || limit > MAX_ALTERNATIVES) {
            throw new DomainException(BuildErrorCode.BUILD_COMPOSITION_INVALID,
                    "Alternative limit must be between 1 and 20.");
        }
        Objects.requireNonNull(productId, "productId");
        List<LineSpec> specs = toSpecs(lines);
        BuildCompositionPolicy.requireWellFormed(specs);
        Map<UUID, ProductView> products = loadProducts(specs);
        List<BuildItem> items = resolveItems(specs, products);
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
                    "The product to replace must be present in the build request.", Map.of("productId", productId),
                    List.of(new FieldIssue("productId", "Product is not present in lines.")));
        }

        BuildItem target = items.get(targetIndex);
        Set<UUID> excludedIds = specs.stream().map(LineSpec::productId).collect(Collectors.toUnmodifiableSet());
        int candidateLimit = Math.min(MAX_CANDIDATES_TO_EVALUATE, limit * 5);
        List<ProductView> candidates = catalog.findAvailableAlternatives(target.category(), excludedIds,
                target.quantity(), candidateLimit);
        Map<UUID, ProductView> productsWithCandidates = new HashMap<>(products);
        candidates.forEach(candidate -> productsWithCandidates.put(candidate.id(), candidate));

        List<AlternativeEvaluationView> evaluated = new ArrayList<>();
        for (ProductView candidate : candidates) {
            if (candidate.category() != target.category() || excludedIds.contains(candidate.id())
                    || candidate.availableQuantity() < target.quantity()) {
                continue;
            }
            List<LineSpec> replaced = new ArrayList<>(specs);
            replaced.set(targetIndex, new LineSpec(candidate.id(), target.quantity()));
            List<BuildItem> replacedItems = resolveItems(replaced, productsWithCandidates);
            BuildCompositionPolicy.requireValid(replacedItems);
            BuildEvaluationView result = evaluateResolved(replaced, targetBudgetVnd, productsWithCandidates);
            if (result.valid()) {
                evaluated.add(new AlternativeEvaluationView(toAlternativeProductView(candidate), result));
            }
        }
        Comparator<AlternativeEvaluationView> ranking = alternativeRanking(targetBudgetVnd);
        return evaluated.stream().sorted(ranking).limit(limit).toList();
    }

    private BuildEvaluationView evaluateResolved(List<LineSpec> specs, Long targetBudgetVnd,
                                                 Map<UUID, ProductView> products) {
        List<BuildItem> items = resolveItems(specs, products);
        BuildCompositionPolicy.requireValid(items);
        BuildComposition composition = new BuildComposition(items);
        Map<UUID, Map<String, String>> specsByProduct = new HashMap<>();
        products.forEach((id, product) -> specsByProduct.put(id, product.specs()));
        CompletenessResult completenessResult = completeness.evaluate(composition, specsByProduct);
        CompatibilityReport report = compatibility.check(toSnapshot(composition, products));

        List<LineEvaluation> lines = new ArrayList<>();
        List<AvailabilityIssue> availabilityIssues = new ArrayList<>();
        List<Long> lineTotals = new ArrayList<>();
        for (BuildItem item : composition.items()) {
            ProductView product = products.get(item.productId());
            long lineTotal = BuildCostCalculator.lineTotal(product.unitPriceVnd(), item.quantity());
            lineTotals.add(lineTotal);
            boolean available = product.availableQuantity() >= item.quantity();
            if (!available) {
                String reason = product.availableQuantity() == 0 ? "OUT_OF_STOCK" : "INSUFFICIENT";
                String message = product.availableQuantity() == 0
                        ? "The product is out of stock."
                        : "Available stock is lower than the requested quantity.";
                String action = product.availableQuantity() == 0
                        ? "Choose another product."
                        : "Reduce the quantity or choose another product.";
                availabilityIssues.add(new AvailabilityIssue(item.productId(), reason, message, action));
            }
            lines.add(new LineEvaluation(product.id(), product.category(), product.name(), product.unitPriceVnd(),
                    item.quantity(), lineTotal, available));
        }
        long total = BuildCostCalculator.total(lineTotals);
        Long budgetDifference = targetBudgetVnd == null ? null : targetBudgetVnd - total;
        var buildValidity = validity.evaluate(completenessResult, report);
        return new BuildEvaluationView(lines, total, budgetDifference, completenessResult.complete(),
                completenessResult.missingCategories(), buildValidity.valid(), buildValidity.fullyVerified(),
                report, completenessResult.issues(), availabilityIssues);
    }

    private Map<UUID, ProductView> loadProducts(List<LineSpec> specs) {
        if (specs.isEmpty()) {
            return Map.of();
        }
        List<UUID> ids = specs.stream().map(LineSpec::productId).toList();
        Map<UUID, ProductView> byId = new LinkedHashMap<>();
        for (ProductView product : catalog.findByIds(ids)) {
            byId.put(product.id(), product);
        }
        List<FieldIssue> issues = new ArrayList<>();
        List<UUID> unknown = new ArrayList<>();
        for (int index = 0; index < specs.size(); index++) {
            UUID id = specs.get(index).productId();
            if (!byId.containsKey(id)) {
                unknown.add(id);
                issues.add(new FieldIssue("lines[" + index + "].productId", "Product was not found in the catalog."));
            }
        }
        if (!issues.isEmpty()) {
            throw new DomainException(BuildErrorCode.BUILD_PRODUCT_UNKNOWN,
                    "One or more products were not found in the catalog.", Map.of("productIds", unknown), issues);
        }
        return byId;
    }

    private static List<BuildLine> immutableLines(List<BuildLine> lines) {
        Objects.requireNonNull(lines, "lines");
        if (lines.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Build lines must not contain null values.");
        }
        return List.copyOf(lines);
    }

    private static List<LineSpec> toSpecs(List<BuildLine> lines) {
        return immutableLines(lines).stream().map(line -> new LineSpec(line.productId(), line.quantity())).toList();
    }

    private static List<BuildItem> resolveItems(List<LineSpec> specs, Map<UUID, ProductView> products) {
        return specs.stream().map(spec -> new BuildItem(spec.productId(), products.get(spec.productId()).category(),
                spec.quantity())).toList();
    }

    private static BuildSnapshot toSnapshot(BuildComposition composition, Map<UUID, ProductView> products) {
        List<ComponentView> components = composition.items().stream().map(item -> {
            ProductView product = products.get(item.productId());
            return new ComponentView(item.productId(), item.category(), product.name(), item.quantity(),
                    SpecValues.of(product.specs()));
        }).toList();
        return new BuildSnapshot(components);
    }

    private static Comparator<AlternativeEvaluationView> alternativeRanking(Long targetBudgetVnd) {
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

    private static AlternativeProductView toAlternativeProductView(ProductView product) {
        return new AlternativeProductView(product.id(), product.category(), product.name(), product.unitPriceVnd(),
                product.availableQuantity());
    }

    private static void requireBudget(Long targetBudgetVnd) {
        if (targetBudgetVnd != null && targetBudgetVnd < 0) {
            throw new DomainException(BuildErrorCode.BUILD_INVALID_BUDGET,
                    "Target budget must not be negative.", Map.of("targetBudgetVnd", targetBudgetVnd));
        }
    }
}
