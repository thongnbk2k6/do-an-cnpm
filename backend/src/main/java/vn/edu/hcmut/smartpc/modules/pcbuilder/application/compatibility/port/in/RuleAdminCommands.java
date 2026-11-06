package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;

/** Lệnh đầu vào của quản trị rule. */
public final class RuleAdminCommands {

    private RuleAdminCommands() {
    }

    /** API-59: test case mới. name được cắt khoảng trắng đầu cuối trong domain. */
    public record NewTestCase(String name, String description, BuildSnapshot payload,
                              List<ExpectedFinding> expectedFindings) {
    }
}
