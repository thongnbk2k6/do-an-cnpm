package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.module;

import java.util.Objects;
import java.util.Set;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogSpecApi;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.SpecCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

/** Chuyển yêu cầu của module PC Builder qua public API của Catalog. */
public final class SpecCatalogModuleGateway implements SpecCatalogPort {

    private final CatalogSpecApi catalogSpecApi;

    public SpecCatalogModuleGateway(CatalogSpecApi catalogSpecApi) {
        this.catalogSpecApi = Objects.requireNonNull(catalogSpecApi, "catalogSpecApi");
    }

    @Override
    public Set<String> definedKeys(ProductCategory category) {
        Objects.requireNonNull(category, "category");
        return Set.copyOf(catalogSpecApi.definedSpecKeys(category.name()));
    }
}
