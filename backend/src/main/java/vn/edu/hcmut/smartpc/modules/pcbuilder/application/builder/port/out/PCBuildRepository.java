package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out;

import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;

public interface PCBuildRepository {
    Optional<PCBuild> findByIdAndCustomerId(UUID buildId, UUID customerId);
    PageResult<PCBuild> findPageByCustomerId(UUID customerId, PageSpec page);
    PCBuild save(PCBuild build);
    void delete(UUID buildId);
}
