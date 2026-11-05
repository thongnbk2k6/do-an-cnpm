package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ValidateCartCompatibilityUseCase.CartCompatibilityView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.BlockingCompatibility;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.CleanCompatibility;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.FakeCatalog;

class CartCompatibilityServiceTest {

    private static CartCompatibilityService service(CheckCompatibilityUseCase compatibility) {
        return new CartCompatibilityService(new FakeCatalog(catalog()), compatibility);
    }

    @Test
    void emptyCartIsCompatibleWithoutTouchingCatalog() {
        FakeCatalog products = new FakeCatalog(catalog());

        CartCompatibilityView view = new CartCompatibilityService(products, new CleanCompatibility()).check(List.of());

        assertTrue(view.compatible());
        assertTrue(view.findings().isEmpty());
        assertEquals(0, products.calls());
    }

    @Test
    void incompleteCartIsCheckedOnlyForCompatibility() {
        CartCompatibilityView view = service(new CleanCompatibility()).check(List.of(new BuildLine(id(1), 1)));

        assertTrue(view.compatible());
    }

    @Test
    void blockingFindingMakesCartIncompatible() {
        CartCompatibilityView view = service(new BlockingCompatibility(Set.of(id(7))))
                .check(List.of(new BuildLine(id(1), 1), new BuildLine(id(7), 1)));

        assertFalse(view.compatible());
        assertEquals(1, view.findings().size());
        assertEquals(FindingKind.RULE_VIOLATION, view.findings().get(0).kind());
        assertEquals(Severity.BLOCKING, view.findings().get(0).severity());
    }

    @Test
    void unknownProductIsReportedWithItsPosition() {
        DomainException ex = assertThrows(DomainException.class, () -> service(new CleanCompatibility())
                .check(List.of(new BuildLine(id(1), 1), new BuildLine(id(999), 1))));

        assertEquals(BuildErrorCode.BUILD_PRODUCT_UNKNOWN, ex.code());
        assertEquals("items[1].productId", ex.fieldIssues().get(0).field());
    }

    @Test
    void malformedLineIsRejectedBeforeCatalogLookup() {
        FakeCatalog products = new FakeCatalog(catalog());
        CartCompatibilityService service = new CartCompatibilityService(products, new CleanCompatibility());

        DomainException ex = assertThrows(DomainException.class,
                () -> service.check(List.of(new BuildLine(id(1), 0))));

        assertEquals(BuildErrorCode.BUILD_COMPOSITION_INVALID, ex.code());
        assertEquals(0, products.calls());
    }
}
