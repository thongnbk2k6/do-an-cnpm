package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class BuildManagementRequests {
    private BuildManagementRequests() { }

    public record CreateBuildRequest(
            @NotBlank @Size(max = 100) String name,
            @PositiveOrZero Long targetBudgetVnd,
            @NotNull @Size(max = 16) List<@NotNull @Valid BuildItemRequest> items) { }

    public record BuildItemRequest(
            @NotNull UUID productId,
            @Min(1) @Max(8) Integer quantity) { }

    public record UpdateBuildRequest(
            @Size(max = 100) String name,
            @PositiveOrZero Long targetBudgetVnd,
            Boolean clearTargetBudget) { }

    public record AddItemRequest(
            @NotNull UUID productId,
            @Min(1) @Max(8) Integer quantity) { }

    public record UpdateItemRequest(
            UUID productId,
            @Min(1) @Max(8) Integer quantity) { }
}
