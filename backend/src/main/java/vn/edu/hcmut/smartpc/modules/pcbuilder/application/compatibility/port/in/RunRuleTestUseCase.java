package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in;

import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport;

/** Chạy bộ kiểm thử của rule (API-61). */
public interface RunRuleTestUseCase {

    /**
     * Chạy test case trong CSDL và golden case của rule. Không ghi CSDL và không đổi trạng thái rule.
     * Báo cáo có thể có case thất bại; endpoint vẫn trả 200 vì đây là kết quả kiểm thử, không phải lỗi nghiệp vụ.
     */
    RuleTestReport run(UUID ruleId);
}
