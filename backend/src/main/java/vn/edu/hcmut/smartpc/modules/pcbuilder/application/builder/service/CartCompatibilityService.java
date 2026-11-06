package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ValidateCartCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.LineSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.policy.BuildCompositionPolicy;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.SpecValues;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

// Checks one PC configuration from the cart. Commerce must submit each configuration separately.
public final class CartCompatibilityService implements ValidateCartCompatibilityUseCase {

    private final ProductCatalogPort catalog;
    private final CheckCompatibilityUseCase compatibility;

    public CartCompatibilityService(ProductCatalogPort catalog, CheckCompatibilityUseCase compatibility) {
        this.catalog = Objects.requireNonNull(catalog, "catalog cannot be null");
        this.compatibility = Objects.requireNonNull(compatibility, "compatibility cannot be null");
    }

    @Override
    public CartCompatibilityView check(List<BuildLine> items) {
        Objects.requireNonNull(items, "items cannot be null");
        if (items.isEmpty()) {
            return new CartCompatibilityView(true, List.of());
        }
        BuildCompositionPolicy.requireWellFormed(items.stream()
                .map(line -> new LineSpec(line.productId(), line.quantity()))
                .toList());
        List<UUID> ids = items.stream().map(BuildLine::productId).toList();
        Map<UUID, ProductView> byId = loadProducts(ids);
        BuildCompositionPolicy.requireValid(items.stream()
                .map(line -> new BuildItem(line.productId(), byId.get(line.productId()).category(), line.quantity()))
                .toList());
        List<ComponentView> components = items.stream()
                .map(line -> {
                    ProductView product = byId.get(line.productId());
                    return new ComponentView(product.id(), product.category(), product.name(), line.quantity(),
                            SpecValues.of(product.specs()));
                })
                .toList();
        CompatibilityReport report = compatibility.check(new BuildSnapshot(components));
        return new CartCompatibilityView(!report.hasBlocking(), report.findings());
    }

    private Map<UUID, ProductView> loadProducts(List<UUID> productIds) {
        Map<UUID, ProductView> result = new HashMap<>();
        catalog.findByIds(productIds).forEach(p -> result.put(p.id(), p));
        List<FieldIssue> issues = new ArrayList<>();
        for (int i = 0; i < productIds.size(); i++) {
            UUID id = productIds.get(i);
            if (!result.containsKey(id)) {
                issues.add(new FieldIssue("items[" + i + "].productId", "Product was not found in the catalog."));
            }
        }
        if (!issues.isEmpty()) {
            throw new DomainException(BuildErrorCode.BUILD_PRODUCT_UNKNOWN,
                    "One or more products were not found in the catalog.", Map.of(), issues);
        }
        return result;
    }
}
