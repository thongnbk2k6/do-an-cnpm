package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;

/** Kiểm tra cấu hình máy tính theo bộ rule tương thích đang có hiệu lực. */
public interface CheckCompatibilityUseCase {

    CompatibilityReport check(BuildSnapshot snapshot);
}
