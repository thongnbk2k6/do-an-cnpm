package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;

// Cổng vào cho nghiệp vụ thẩm định tương thích linh kiện giỏ hàng (FR-21).
public interface ValidateCartCompatibilityUseCase {

    CartCompatibilityView check(List<BuildLine> items);

    record CartCompatibilityView(boolean compatible, List<Finding> findings) {
        public CartCompatibilityView {
            findings = findings == null ? List.of() : List.copyOf(findings);
        }
    }
}
