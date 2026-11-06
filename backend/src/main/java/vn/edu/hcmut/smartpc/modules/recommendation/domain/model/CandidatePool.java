package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class CandidatePool {

    public static final List<ProductCategory> CATEGORIES = List.of(
            ProductCategory.CPU, ProductCategory.MOTHERBOARD, ProductCategory.MEMORY, ProductCategory.STORAGE,
            ProductCategory.PSU, ProductCategory.CASE, ProductCategory.COOLER, ProductCategory.GPU);
    public static final int MAX_PER_CATEGORY = 15;

    private static final Map<ProductCategory, Double> BUDGET_SHARE = Map.of(
            ProductCategory.CPU, 0.25,
            ProductCategory.GPU, 0.30,
            ProductCategory.MOTHERBOARD, 0.12,
            ProductCategory.MEMORY, 0.08,
            ProductCategory.STORAGE, 0.08,
            ProductCategory.PSU, 0.07,
            ProductCategory.CASE, 0.05,
            ProductCategory.COOLER, 0.05);

    private final Map<ProductCategory, List<PoolProduct>> byCategory;
    private final Map<UUID, PoolProduct> byId;

    private CandidatePool(Map<ProductCategory, List<PoolProduct>> byCategory) {
        this.byCategory = byCategory;
        Map<UUID, PoolProduct> index = new LinkedHashMap<>();
        for (List<PoolProduct> products : byCategory.values()) {
            for (PoolProduct product : products) {
                index.put(product.productId(), product);
            }
        }
        this.byId = Map.copyOf(index);
    }

    public static CandidatePool of(Collection<PoolProduct> products, long budgetVnd) {
        Objects.requireNonNull(products, "products");
        if (budgetVnd <= 0) {
            throw new IllegalArgumentException("budgetVnd must be positive");
        }
        Map<UUID, PoolProduct> unique = new LinkedHashMap<>();
        for (PoolProduct product : products) {
            if (product == null || !product.purchasable() || product.unitPriceVnd() > budgetVnd
                    || !CATEGORIES.contains(product.category())) {
                continue;
            }
            unique.putIfAbsent(product.productId(), product);
        }
        Map<ProductCategory, List<PoolProduct>> grouped = new EnumMap<>(ProductCategory.class);
        for (ProductCategory category : CATEGORIES) {
            long target = Math.round(budgetVnd * BUDGET_SHARE.get(category));
            List<PoolProduct> ranked = unique.values().stream()
                    .filter(product -> product.category() == category)
                    .sorted(Comparator.comparingLong((PoolProduct product) -> Math.abs(product.unitPriceVnd() - target))
                            .thenComparing(PoolProduct::productId))
                    .limit(MAX_PER_CATEGORY)
                    .toList();
            grouped.put(category, ranked);
        }
        return new CandidatePool(Collections.unmodifiableMap(grouped));
    }

    public List<PoolProduct> products(ProductCategory category) {
        return byCategory.getOrDefault(category, List.of());
    }

    public static Map<ProductCategory, Long> targetPrices(long budgetVnd) {
        Map<ProductCategory, Long> targets = new EnumMap<>(ProductCategory.class);
        BUDGET_SHARE.forEach((category, share) -> targets.put(category, Math.round(budgetVnd * share)));
        return Map.copyOf(targets);
    }

    public Optional<PoolProduct> find(UUID productId) {
        return Optional.ofNullable(byId.get(productId));
    }

    public boolean contains(UUID productId) {
        return byId.containsKey(productId);
    }

    public int size() {
        return byId.size();
    }
}
