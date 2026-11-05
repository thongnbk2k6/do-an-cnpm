package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record BuildAlternativesRequest(@NotNull UUID productId,
                                       @NotNull @Size(max = 16) List<@NotNull @Valid BuildLineRequest> lines,
                                       @PositiveOrZero Long targetBudgetVnd,
                                       @Min(1) @Max(20) Integer limit) {
}
