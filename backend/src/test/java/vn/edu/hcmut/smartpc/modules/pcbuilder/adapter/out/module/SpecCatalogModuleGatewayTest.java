package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogSpecApi;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

class SpecCatalogModuleGatewayTest {

    @Test
    void mapsCategoryToCatalogBoundaryAndReturnsAnImmutableKeySet() {
        AtomicReference<String> categoryCode = new AtomicReference<>();
        CatalogSpecApi catalog = category -> {
            categoryCode.set(category);
            return Set.of("socket");
        };
        SpecCatalogModuleGateway gateway = new SpecCatalogModuleGateway(catalog);

        Set<String> keys = gateway.definedKeys(ProductCategory.MOTHERBOARD);

        assertThat(categoryCode).hasValue("MOTHERBOARD");
        assertThat(keys).containsExactly("socket");
        assertThatThrownBy(() -> keys.add("memory_type"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
