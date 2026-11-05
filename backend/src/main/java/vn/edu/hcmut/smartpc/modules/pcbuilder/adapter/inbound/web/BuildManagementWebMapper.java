package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import java.util.List;
import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.AddItemRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.BuildItemRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.CreateBuildRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.UpdateBuildRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementRequests.UpdateItemRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.AddItemResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.BuildDetailResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.BuildResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.ItemResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildManagementResponses.PageResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageResult;

final class BuildManagementWebMapper {
    private static final int DEFAULT_QUANTITY = 1;

    private BuildManagementWebMapper() { }

    static BuildCommands.CreateBuild toCreate(CreateBuildRequest request) {
        Objects.requireNonNull(request, "request");
        List<vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine> items =
                request.items().stream().map(BuildManagementWebMapper::toLine).toList();
        return new BuildCommands.CreateBuild(request.name(), request.targetBudgetVnd(), items);
    }

    static BuildCommands.UpdateBuild toUpdate(UpdateBuildRequest request) {
        Objects.requireNonNull(request, "request");
        return new BuildCommands.UpdateBuild(request.name(), request.targetBudgetVnd(),
                Boolean.TRUE.equals(request.clearTargetBudget()));
    }

    static BuildCommands.AddItem toAddItem(AddItemRequest request) {
        Objects.requireNonNull(request, "request");
        return new BuildCommands.AddItem(request.productId(), quantityOrDefault(request.quantity()));
    }

    static BuildCommands.UpdateItem toUpdateItem(UpdateItemRequest request) {
        Objects.requireNonNull(request, "request");
        return new BuildCommands.UpdateItem(request.productId(), request.quantity());
    }

    static BuildResponse toResponse(BuildViews.BuildView view) {
        List<ItemResponse> items = view.items().stream()
                .map(item -> new ItemResponse(item.productId(), item.category(), item.quantity())).toList();
        return new BuildResponse(view.id(), view.name(), view.targetBudgetVnd(), view.version(), items,
                view.createdAt(), view.updatedAt());
    }

    static BuildDetailResponse toDetail(BuildViews.BuildDetailView view) {
        return new BuildDetailResponse(toResponse(view.build()), BuildWebMapper.toResponse(view.evaluation()));
    }

    static AddItemResponse toAddItem(BuildViews.AddItemResult result) {
        return new AddItemResponse(toResponse(result.build()), result.replacedProductId());
    }

    static PageResponse<BuildResponse> toPage(PageResult<BuildViews.BuildView> page) {
        return new PageResponse<>(page.content().stream().map(BuildManagementWebMapper::toResponse).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }

    private static vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine toLine(
            BuildItemRequest item) {
        return new vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine(
                item.productId(), quantityOrDefault(item.quantity()));
    }

    private static int quantityOrDefault(Integer quantity) {
        return quantity == null ? DEFAULT_QUANTITY : quantity;
    }
}
