package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.AddItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.CreateBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.UpdateBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.UpdateItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.AddItemResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.BuildDetailView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.BuildView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageSpec;

public interface ManageBuildUseCase {
    BuildView create(UUID customerId, CreateBuild command);
    PageResult<BuildView> list(UUID customerId, PageSpec page);
    BuildDetailView get(UUID customerId, UUID buildId);
    BuildView update(UUID customerId, UUID buildId, Long expectedVersion, UpdateBuild command);
    void delete(UUID customerId, UUID buildId, Long expectedVersion);
    BuildView copy(UUID customerId, UUID buildId);
    AddItemResult addItem(UUID customerId, UUID buildId, Long expectedVersion, AddItem command);
    BuildView updateItem(UUID customerId, UUID buildId, UUID productId, Long expectedVersion, UpdateItem command);
    void removeItem(UUID customerId, UUID buildId, UUID productId, Long expectedVersion);
    BuildEvaluationView validate(UUID customerId, UUID buildId);
    BuildEvaluationView validateForPurchase(UUID customerId, UUID buildId);
    java.util.List<AlternativeEvaluationView> alternatives(UUID customerId, UUID buildId, UUID productId, int limit);
}
