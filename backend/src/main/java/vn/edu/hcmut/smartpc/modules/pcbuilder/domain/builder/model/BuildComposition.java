package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record BuildComposition(List<BuildItem> items) {

    public BuildComposition {
        items = List.copyOf(Objects.requireNonNull(items, "items"));
    }

    // Tiện ích tạo BuildComposition từ danh sách items.
    public static BuildComposition of(List<BuildItem> items) {
        return new BuildComposition(items);
    }

    public List<BuildItem> itemsOf(ProductCategory category) {
        return items.stream().filter(item -> item.category() == category).toList();
    }

    public boolean contains(ProductCategory category) {
        return items.stream().anyMatch(item -> item.category() == category);
    }

    public List<ProductCategory> missingMandatoryCategories() {
        List<ProductCategory> mandatory = List.of(ProductCategory.CPU, ProductCategory.MOTHERBOARD,
                ProductCategory.MEMORY, ProductCategory.STORAGE, ProductCategory.PSU, ProductCategory.CASE);
        return mandatory.stream().filter(category -> !contains(category)).toList();
    }

    public BuildComposition replacing(UUID productId, BuildItem replacement) {
        List<BuildItem> next = new ArrayList<>(items.size());
        boolean found = false;
        for (BuildItem item : items) {
            if (item.productId().equals(productId)) {
                next.add(replacement);
                found = true;
            } else {
                next.add(item);
            }
        }
        if (!found) {
            throw new IllegalArgumentException("productId is not part of this composition");
        }
        return new BuildComposition(next);
    }
}
