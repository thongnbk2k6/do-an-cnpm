package vn.edu.hcmut.smartpc.modules.pcbuilder.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.PCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.PowerSummary;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;

// Lớp hỗ trợ kiểm thử dùng chung cho application và adapter của pcbuilder.
public final class PcBuilderTestSupport {

    public static final Instant NOW = Instant.parse("2026-11-05T00:00:00Z");

    private PcBuilderTestSupport() {
    }

    public static UUID id(int n) {
        return UUID.fromString(String.format("00000000-0000-4000-8000-%012d", n));
    }

    public static Clock fixedClock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }

    public static List<ProductView> catalog() {
        return List.of(
                product(1, ProductCategory.CPU, 5_000_000L, 10, Map.of("socket", "AM5",
                        "cpu_max_sustained_power_w", "142", "integrated_gpu", "true", "cooler_included", "true")),
                product(12, ProductCategory.CPU, 4_000_000L, 10, Map.of("socket", "AM5",
                        "cpu_max_sustained_power_w", "120", "integrated_gpu", "true", "cooler_included", "false")),
                product(2, ProductCategory.MOTHERBOARD, 4_000_000L, 10, Map.of("socket", "AM5",
                        "memory_type", "DDR5", "form_factor", "ATX")),
                product(3, ProductCategory.MEMORY, 1_500_000L, 10, Map.of("memory_type", "DDR5")),
                product(4, ProductCategory.MEMORY, 1_600_000L, 0, Map.of("memory_type", "DDR5")),
                product(6, ProductCategory.STORAGE, 2_000_000L, 10, Map.of("form_factor", "M2",
                        "interface", "PCIe", "protocol", "NVMe")),
                product(7, ProductCategory.PSU, 2_500_000L, 10, Map.of("wattage_w", "750", "form_factor", "ATX")),
                product(8, ProductCategory.CASE, 2_000_000L, 10, Map.of("max_motherboard_form_factor", "ATX")),
                product(9, ProductCategory.COOLER, 1_000_000L, 10, Map.of("supported_sockets", "AM5")),
                product(10, ProductCategory.GPU, 9_000_000L, 10, Map.of("gpu_board_power_w", "300")),
                product(11, ProductCategory.ACCESSORY, 300_000L, 10, Map.of()));
    }

    public static ProductView product(int n, ProductCategory category, long price, int stock, Map<String, String> specs) {
        return new ProductView(id(n), category, "SP " + n, price, true, stock, specs);
    }

    public static final class FakeCatalog implements ProductCatalogPort {

        private final Map<UUID, ProductView> products = new HashMap<>();
        private int calls;

        public FakeCatalog(Collection<ProductView> items) {
            items.forEach(item -> products.put(item.id(), item));
        }

        @Override
        public List<ProductView> findByIds(Collection<UUID> ids) {
            calls++;
            List<ProductView> found = new ArrayList<>();
            for (UUID id : ids) {
                if (products.containsKey(id)) {
                    found.add(products.get(id));
                }
            }
            return found;
        }

        @Override
        public List<ProductView> findAvailableAlternatives(ProductCategory category,
                                                           Collection<UUID> excludedProductIds,
                                                           int requiredQuantity, int limit) {
            calls++;
            return products.values().stream()
                    .filter(product -> product.category() == category)
                    .filter(product -> !excludedProductIds.contains(product.id()))
                    .filter(product -> product.availableQuantity() >= requiredQuantity)
                    .sorted(Comparator.comparingLong(ProductView::unitPriceVnd).thenComparing(ProductView::id))
                    .limit(limit)
                    .toList();
        }

        @Override
        public List<ProductView> findByCategory(ProductCategory category) {
            calls++;
            return products.values().stream()
                    .filter(product -> product.category() == category)
                    .sorted(Comparator.comparing((ProductView product) -> product.id().toString()))
                    .toList();
        }

        public int calls() {
            return calls;
        }
    }

    public static final class CleanCompatibility implements CheckCompatibilityUseCase {

        @Override
        public CompatibilityReport check(BuildSnapshot snapshot) {
            return new CompatibilityReport(List.of(), new PowerSummary(null, null, null));
        }
    }

    public static final class BlockingCompatibility implements CheckCompatibilityUseCase {

        private final Set<UUID> blocked;

        public BlockingCompatibility(Set<UUID> blocked) {
            this.blocked = Set.copyOf(blocked);
        }

        @Override
        public CompatibilityReport check(BuildSnapshot snapshot) {
            List<Finding> findings = snapshot.components().stream()
                    .filter(component -> blocked.contains(component.productId()))
                    .map(component -> new Finding(FindingKind.RULE_VIOLATION, Severity.BLOCKING, "TEST_BLOCK",
                            List.of(component.productId()), "Component blocked in test.", "Choose another component."))
                    .toList();
            return new CompatibilityReport(findings, new PowerSummary(null, null, null));
        }
    }

    public static final class MissingDataCompatibility implements CheckCompatibilityUseCase {

        private final Set<UUID> missingData;

        public MissingDataCompatibility(Set<UUID> missingData) {
            this.missingData = Set.copyOf(missingData);
        }

        @Override
        public CompatibilityReport check(BuildSnapshot snapshot) {
            List<Finding> findings = snapshot.components().stream()
                    .filter(component -> missingData.contains(component.productId()))
                    .map(component -> new Finding(FindingKind.MISSING_DATA, Severity.WARNING, "TEST_MISSING",
                            List.of(component.productId()), "Missing data in test.", "Provide specs."))
                    .toList();
            return new CompatibilityReport(findings, new PowerSummary(null, null, null));
        }
    }

    public static final class InMemoryPCBuildRepository implements PCBuildRepository {

        private final Map<UUID, PCBuild> stored = new HashMap<>();

        @Override
        public Optional<PCBuild> findByIdAndCustomerId(UUID buildId, UUID customerId) {
            PCBuild build = stored.get(buildId);
            if (build == null || !build.customerId().equals(customerId)) {
                return Optional.empty();
            }
            return Optional.of(copy(build, build.version()));
        }

        @Override
        public PageResult<PCBuild> findPageByCustomerId(UUID customerId, PageSpec page) {
            List<PCBuild> owned = stored.values().stream()
                    .filter(build -> build.customerId().equals(customerId))
                    .sorted(Comparator.comparing(PCBuild::updatedAt).reversed())
                    .map(build -> copy(build, build.version()))
                    .toList();
            int offset = page.page() * page.size();
            int from = Math.min(offset, owned.size());
            int to = Math.min(from + page.size(), owned.size());
            return new PageResult<>(owned.subList(from, to), page.page(), page.size(), owned.size());
        }

        @Override
        public PCBuild save(PCBuild build) {
            PCBuild previous = stored.get(build.id());
            long next = previous == null ? 0L : previous.version() + 1;
            PCBuild persisted = copy(build, next);
            stored.put(build.id(), persisted);
            return copy(persisted, next);
        }

        @Override
        public void delete(UUID buildId) {
            stored.remove(buildId);
        }

        public long versionOf(UUID buildId) {
            return stored.get(buildId).version();
        }

        private static PCBuild copy(PCBuild build, long version) {
            return PCBuild.restore(build.id(), build.customerId(), build.name(), build.targetBudgetVnd(),
                    build.items(), version, build.createdAt(), build.updatedAt());
        }
    }

    public static final class DirectUnitOfWork implements UnitOfWork {

        @Override
        public <T> T execute(Supplier<T> action) {
            return action.get();
        }

        @Override
        public void execute(Runnable action) {
            action.run();
        }

        @Override
        public void afterCommit(Runnable callback) {
            if (callback != null) {
                callback.run();
            }
        }
    }

    public static final class SequentialIds implements Supplier<UUID> {

        private final AtomicInteger next = new AtomicInteger(1000);

        @Override
        public UUID get() {
            return id(next.getAndIncrement());
        }
    }
}
