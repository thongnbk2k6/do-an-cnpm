package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ComponentDemandUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ComponentDemandUseCase.ComponentDemandView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.BuildDemandPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

class ComponentDemandServiceTest {

    private static final Instant FROM = Instant.parse("2026-11-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-11-05T00:00:00Z");

    @Test
    void mapsDemandRowsFromPort() {
        ComponentDemandService service = new ComponentDemandService((from, to, limit) -> List.of(
                new BuildDemandPort.DemandRow(id(1), ProductCategory.CPU, 7L)));

        List<ComponentDemandView> views = service.topSelected(FROM, TO, 5);

        assertEquals(1, views.size());
        assertEquals(id(1), views.get(0).productId());
        assertEquals(ProductCategory.CPU, views.get(0).category());
        assertEquals(7L, views.get(0).selectionCount());
    }

    @Test
    void rejectsInvalidArgumentsBeforeCallingPort() {
        ComponentDemandService service = new ComponentDemandService((from, to, limit) -> {
            throw new AssertionError("Port should not be called when arguments are invalid.");
        });

        DomainException reversed = assertThrows(DomainException.class, () -> service.topSelected(TO, FROM, 5));
        assertEquals(BuildErrorCode.VALIDATION_FAILED, reversed.code());

        DomainException noLimit = assertThrows(DomainException.class, () -> service.topSelected(FROM, TO, 0));
        assertEquals(BuildErrorCode.VALIDATION_FAILED, noLimit.code());

        DomainException tooMany = assertThrows(DomainException.class,
                () -> service.topSelected(FROM, TO, ComponentDemandUseCase.MAX_LIMIT + 1));
        assertEquals(BuildErrorCode.VALIDATION_FAILED, tooMany.code());
    }
}
