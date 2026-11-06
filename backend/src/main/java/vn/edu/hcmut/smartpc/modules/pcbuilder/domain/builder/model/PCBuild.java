package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.policy.BuildCompositionPolicy;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

/** Aggregate root for one customer's saved PC configuration. */
public final class PCBuild {

    public static final int NAME_MAX_LENGTH = 100;

    private final UUID id;
    private final UUID customerId;
    private String name;
    private Long targetBudgetVnd;
    private final List<BuildItem> items;
    private long version;
    private final Instant createdAt;
    private Instant updatedAt;

    private PCBuild(UUID id, UUID customerId, String name, Long targetBudgetVnd, List<BuildItem> items,
                    long version, Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        this.name = normalizeName(name);
        this.targetBudgetVnd = normalizeBudget(targetBudgetVnd);
        this.items = new ArrayList<>(Objects.requireNonNull(items, "items"));
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        BuildCompositionPolicy.requireValid(this.items);
    }

    public static PCBuild create(UUID id, UUID customerId, String name, Long targetBudgetVnd, Instant now) {
        return new PCBuild(id, customerId, name, targetBudgetVnd, List.of(), 0, now, now);
    }

    public static PCBuild restore(UUID id, UUID customerId, String name, Long targetBudgetVnd,
                                  List<BuildItem> items, long version, Instant createdAt, Instant updatedAt) {
        return new PCBuild(id, customerId, name, targetBudgetVnd, items, version, createdAt, updatedAt);
    }

    public void rename(String newName, Instant now) {
        String normalized = normalizeName(newName);
        if (!name.equals(normalized)) {
            name = normalized;
            touch(now);
        }
    }

    public void changeBudget(Long newBudgetVnd, Instant now) {
        Long normalized = normalizeBudget(newBudgetVnd);
        if (!Objects.equals(targetBudgetVnd, normalized)) {
            targetBudgetVnd = normalized;
            touch(now);
        }
    }

    /** Single-slot categories replace their current product; MEMORY and STORAGE accumulate quantities. */
    public Optional<UUID> addItem(UUID productId, ProductCategory category, int quantity, Instant now) {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(now, "now");
        BuildCompositionPolicy.requireQuantityRange(quantity);

        if (isMultiSlot(category)) {
            long total = items.stream().filter(item -> item.category() == category)
                    .mapToLong(BuildItem::quantity).sum() + quantity;
            BuildCompositionPolicy.requireMultiTotal(category, total);
            int existingIndex = indexOf(productId);
            if (existingIndex >= 0) {
                BuildItem existing = items.get(existingIndex);
                if (existing.category() != category) {
                    throw compositionInvalid("Loại sản phẩm không khớp với linh kiện đã lưu trong cấu hình.");
                }
                items.set(existingIndex, new BuildItem(productId, category, existing.quantity() + quantity));
            } else {
                BuildCompositionPolicy.requireLineCount(items.size() + 1);
                items.add(new BuildItem(productId, category, quantity));
            }
            touch(now);
            return Optional.empty();
        }

        BuildCompositionPolicy.requireSingleQuantity(category, quantity);
        Optional<BuildItem> previous = items.stream().filter(item -> item.category() == category).findFirst();
        int resultingLineCount = items.size() + (previous.isPresent() ? 0 : 1);
        BuildCompositionPolicy.requireLineCount(resultingLineCount);
        items.removeIf(item -> item.category() == category);
        items.add(new BuildItem(productId, category, 1));
        touch(now);
        return previous.filter(item -> !item.productId().equals(productId)).map(BuildItem::productId);
    }

    public void updateItem(UUID currentProductId, UUID newProductId, ProductCategory newCategory,
                           int quantity, Instant now) {
        Objects.requireNonNull(currentProductId, "currentProductId");
        Objects.requireNonNull(newProductId, "newProductId");
        Objects.requireNonNull(newCategory, "newCategory");
        int index = indexOf(currentProductId);
        if (index < 0) {
            throw itemNotFound(currentProductId);
        }
        BuildCompositionPolicy.requireQuantityRange(quantity);
        BuildItem current = items.get(index);
        if (newCategory != current.category()) {
            throw compositionInvalid("Chỉ có thể thay thế linh kiện bằng sản phẩm cùng loại.");
        }
        if (!newProductId.equals(currentProductId) && indexOf(newProductId) >= 0) {
            throw new DomainException(BuildErrorCode.BUILD_DUPLICATE_PRODUCT,
                    "Mỗi sản phẩm chỉ được xuất hiện một lần trong cấu hình.", Map.of("productId", newProductId));
        }
        if (isMultiSlot(current.category())) {
            long total = items.stream().filter(item -> item.category() == current.category())
                    .mapToLong(BuildItem::quantity).sum() - current.quantity() + quantity;
            BuildCompositionPolicy.requireMultiTotal(current.category(), total);
        } else {
            BuildCompositionPolicy.requireSingleQuantity(current.category(), quantity);
        }
        items.set(index, new BuildItem(newProductId, current.category(), quantity));
        touch(now);
    }

    public void removeItem(UUID productId, Instant now) {
        int index = indexOf(productId);
        if (index < 0) {
            throw itemNotFound(productId);
        }
        items.remove(index);
        touch(now);
    }

    public void requireVersion(Long expectedVersion) {
        if (expectedVersion != null && expectedVersion != version) {
            throw new DomainException(BuildErrorCode.CONCURRENT_UPDATE,
                    "Cấu hình máy tính đã thay đổi kể từ lần tải trước. Vui lòng tải lại và thử lại.",
                    Map.of("expectedVersion", expectedVersion, "actualVersion", version));
        }
    }

    public PCBuild copyAs(UUID newId, String newName, Instant now) {
        return new PCBuild(newId, customerId, newName, targetBudgetVnd, items, 0, now, now);
    }

    public Optional<BuildItem> findItem(UUID productId) {
        return items.stream().filter(item -> item.productId().equals(productId)).findFirst();
    }

    public UUID id() { return id; }
    public UUID customerId() { return customerId; }
    public String name() { return name; }
    public Long targetBudgetVnd() { return targetBudgetVnd; }
    public List<BuildItem> items() { return List.copyOf(items); }
    public long version() { return version; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }

    private int indexOf(UUID productId) {
        for (int index = 0; index < items.size(); index++) {
            if (items.get(index).productId().equals(productId)) {
                return index;
            }
        }
        return -1;
    }

    private void touch(Instant now) {
        Instant requested = Objects.requireNonNull(now, "now");
        updatedAt = requested.isAfter(updatedAt) ? requested : updatedAt.plusNanos(1);
    }

    private static boolean isMultiSlot(ProductCategory category) {
        return category == ProductCategory.MEMORY || category == ProductCategory.STORAGE;
    }

    private static String normalizeName(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty() || value.codePointCount(0, value.length()) > NAME_MAX_LENGTH) {
            throw new DomainException(BuildErrorCode.BUILD_INVALID_UPDATE,
                    "Tên cấu hình phải có từ 1 đến 100 ký tự.", Map.of(),
                    List.of(new FieldIssue("name", "Tên cấu hình phải có từ 1 đến 100 ký tự.")));
        }
        return value;
    }

    private static Long normalizeBudget(Long budget) {
        if (budget != null && budget < 0) {
            throw new DomainException(BuildErrorCode.BUILD_INVALID_BUDGET,
                    "Ngân sách dự kiến không được âm.", Map.of(),
                    List.of(new FieldIssue("targetBudgetVnd", "Ngân sách dự kiến không được âm.")));
        }
        return budget;
    }

    private static DomainException itemNotFound(UUID productId) {
        return new DomainException(BuildErrorCode.BUILD_ITEM_NOT_FOUND,
                "Không tìm thấy linh kiện trong cấu hình máy tính.", Map.of("productId", productId));
    }

    private static DomainException compositionInvalid(String message) {
        return new DomainException(BuildErrorCode.BUILD_COMPOSITION_INVALID, message);
    }
}
