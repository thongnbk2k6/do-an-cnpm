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
            throw invalid("Cấu hình chỉ được chứa tối đa 16 dòng linh kiện.", "lines");
        }
        Set<UUID> productIds = new HashSet<>();
        for (int index = 0; index < lines.size(); index++) {
            LineSpec line = lines.get(index);
            if (line.quantity() < 1 || line.quantity() > MAX_QUANTITY_PER_LINE) {
                throw invalid("Số lượng phải nằm trong khoảng từ 1 đến 8.", "lines[" + index + "].quantity");
            }
            if (!productIds.add(line.productId())) {
                throw new DomainException(BuildErrorCode.BUILD_DUPLICATE_PRODUCT,
                        "Mỗi sản phẩm chỉ được xuất hiện một lần trong cấu hình.", Map.of("productId", line.productId()),
                        List.of(new FieldIssue("lines[" + index + "].productId", "Sản phẩm bị trùng lặp.")));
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
                    throw invalid("Loại linh kiện này chỉ được chọn một sản phẩm.",
                            "lines[" + indexes.get(1) + "].productId");
                }
                int index = indexes.get(0);
                if (items.get(index).quantity() > 1) {
                    throw invalid("Loại linh kiện chỉ có một vị trí lắp phải có số lượng bằng 1.", "lines[" + index + "].quantity");
                }
            }
            if (category == ProductCategory.MEMORY || category == ProductCategory.STORAGE) {
                long total = indexes.stream().mapToLong(index -> items.get(index).quantity()).sum();
                if (total > MAX_MULTI_SLOT_QUANTITY) {
                    throw invalid("Tổng số lượng của loại linh kiện này không được vượt quá 8.",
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
            throw invalid("Loại linh kiện chỉ có một vị trí lắp phải có số lượng bằng 1.", "quantity");
        }
    }

    public static void requireMultiTotal(ProductCategory category, long total) {
        if (total < 1 || total > MAX_MULTI_SLOT_QUANTITY) {
            throw invalid("Tổng số lượng của loại linh kiện này phải nằm trong khoảng từ 1 đến 8.", "quantity");
        }
    }

    public static void requireLineCount(int lines) {
        if (lines < 0 || lines > MAX_LINES) {
            throw invalid("Cấu hình chỉ được chứa tối đa 16 dòng linh kiện.", "items");
        }
    }

    private static void requireQuantityRange(int quantity, String field) {
        if (quantity < 1 || quantity > MAX_QUANTITY_PER_LINE) {
            throw invalid("Số lượng phải nằm trong khoảng từ 1 đến 8.", field);
        }
    }

    private static DomainException invalid(String message, String field) {
        return new DomainException(BuildErrorCode.BUILD_COMPOSITION_INVALID, message, Map.of(),
                List.of(new FieldIssue(field, message)));
    }
}
