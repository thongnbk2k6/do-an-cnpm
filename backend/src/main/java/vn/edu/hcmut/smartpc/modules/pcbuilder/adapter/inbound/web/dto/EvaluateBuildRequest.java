package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

public record EvaluateBuildRequest(@NotNull @Size(max = 16) List<@NotNull @Valid BuildLineRequest> lines,
                                   @PositiveOrZero Long targetBudgetVnd) {
}
