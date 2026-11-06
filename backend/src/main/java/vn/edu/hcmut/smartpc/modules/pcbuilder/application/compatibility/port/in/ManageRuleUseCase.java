package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminCommands.NewTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleDetailView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleSummaryView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.TestCaseView;

/**
 * Use case quản trị rule tương thích (API-56..60, API-62).
 */
public interface ManageRuleUseCase {

    /** API-56: danh sách toàn bộ rule. */
    List<RuleSummaryView> listRules();

    default List<RuleSummaryView> list() {
        return listRules();
    }

    /** API-57: chi tiết một rule và danh sách test case trong CSDL của nó. */
    RuleDetailView getRule(UUID ruleId);

    default RuleDetailView get(UUID ruleId) {
        return getRule(ruleId);
    }

    /** API-58: đổi tham số của rule. Bắt buộc qua cổng kiểm thử nếu rule đang bật. */
    RuleView updateParameters(UUID actorId, UUID ruleId, Map<String, Long> parameters);

    /** API-62: bật hoặc tắt rule. Bật phải qua cổng kiểm thử, rule bắt buộc không được tắt. */
    RuleView changeStatus(UUID actorId, UUID ruleId, boolean active);

    /** API-59: thêm test case vào CSDL. */
    TestCaseView addTestCase(UUID actorId, UUID ruleId, NewTestCase command);

    /** API-60: xóa test case khỏi CSDL. */
    void deleteTestCase(UUID actorId, UUID ruleId, UUID testCaseId);
}
