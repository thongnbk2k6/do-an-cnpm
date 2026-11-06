package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;

// Compatibility of one PC configuration from a cart (FR-21), without a completeness requirement.
public interface ValidateCartCompatibilityUseCase {

    CartCompatibilityView check(List<BuildLine> items);

    record CartCompatibilityView(boolean compatible, List<Finding> findings) {
        public CartCompatibilityView {
            findings = findings == null ? List.of() : List.copyOf(findings);
        }
    }
}
