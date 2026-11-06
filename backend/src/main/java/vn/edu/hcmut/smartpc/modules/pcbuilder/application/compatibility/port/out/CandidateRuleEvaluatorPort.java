package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;

/**
 * Chạy Compatibility Engine trên danh sách rule ứng viên truyền vào, không đọc cache. Dùng cho cổng kiểm thử:
 * rule ứng viên chưa được lưu nên không thể đi qua CheckCompatibilityUseCase (vốn dùng cache).
 * Chỉ rule có active = true trong danh sách mới được chạy.
 */
public interface CandidateRuleEvaluatorPort {

    CompatibilityReport evaluate(List<RuleConfig> rules, BuildSnapshot snapshot);
}
