package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.policy;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.LineSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

public final class BuildCompositionPolicy {

    public static final int MAX_LINES = 16;
    public static final int MAX_MULTI_SLOT_QUANTITY = 8;
    public static final int MAX_QUANTITY_PER_LINE = 8;

    private BuildCompositionPolicy() {
    }

    public static void requireWellFormed(List<LineSpec> lines) {
        if (lines.size() > MAX_LINES) {
            throw invalid("A build can contain at most 16 lines.", "lines");
        }
        Set<UUID> productIds = new HashSet<>();
        for (int index = 0; index < lines.size(); index++) {
            LineSpec line = lines.get(index);
            if (line.quantity() < 1 || line.quantity() > MAX_QUANTITY_PER_LINE) {
                throw invalid("Quantity must be between 1 and 8.", "lines[" + index + "].quantity");
            }
            if (!productIds.add(line.productId())) {
                throw new DomainException(BuildErrorCode.BUILD_DUPLICATE_PRODUCT,
                        "A product can appear only once in a build.", Map.of("productId", line.productId()),
                        List.of(new FieldIssue("lines[" + index + "].productId", "Duplicate product.")));
            }
        }
    }

    public static void requireValid(List<BuildItem> items) {
        requireLineCount(items.size());
        Map<ProductCategory, List<Integer>> indexesByCategory = java.util.stream.IntStream.range(0, items.size())
                .boxed().collect(Collectors.groupingBy(index -> items.get(index).category()));
        for (Map.Entry<ProductCategory, List<Integer>> entry : indexesByCategory.entrySet()) {
            ProductCategory category = entry.getKey();
            List<Integer> indexes = entry.getValue();
            indexes.forEach(index -> requireQuantityRange(items.get(index).quantity(),
                    "lines[" + index + "].quantity"));
            if (category != ProductCategory.MEMORY && category != ProductCategory.STORAGE) {
                if (indexes.size() > 1) {
                    throw invalid("Only one product is allowed for this component category.",
                            "lines[" + indexes.get(1) + "].productId");
                }
                int index = indexes.get(0);
                if (items.get(index).quantity() > 1) {
                    throw invalid("Single-slot component quantity must be 1.", "lines[" + index + "].quantity");
                }
            }
            if (category == ProductCategory.MEMORY || category == ProductCategory.STORAGE) {
                long total = indexes.stream().mapToLong(index -> items.get(index).quantity()).sum();
                if (total > MAX_MULTI_SLOT_QUANTITY) {
                    throw invalid("The total quantity for this category cannot exceed 8.",
                            "lines[" + indexes.get(indexes.size() - 1) + "].quantity");
                }
            }
        }
    }

    public static void requireQuantityRange(int quantity) {
        requireQuantityRange(quantity, "quantity");
    }

    public static void requireSingleQuantity(ProductCategory category, int quantity) {
        if (quantity != 1) {
            throw invalid("Single-slot component quantity must be 1.", "quantity");
        }
    }

    public static void requireMultiTotal(ProductCategory category, long total) {
        if (total < 1 || total > MAX_MULTI_SLOT_QUANTITY) {
            throw invalid("The total quantity for this category must be between 1 and 8.", "quantity");
        }
    }

    public static void requireLineCount(int lines) {
        if (lines < 0 || lines > MAX_LINES) {
            throw invalid("A build can contain at most 16 lines.", "items");
        }
    }

    private static void requireQuantityRange(int quantity, String field) {
        if (quantity < 1 || quantity > MAX_QUANTITY_PER_LINE) {
            throw invalid("Quantity must be between 1 and 8.", field);
        }
    }

    private static DomainException invalid(String message, String field) {
        return new DomainException(BuildErrorCode.BUILD_COMPOSITION_INVALID, message, Map.of(),
                List.of(new FieldIssue(field, message)));
    }
}
