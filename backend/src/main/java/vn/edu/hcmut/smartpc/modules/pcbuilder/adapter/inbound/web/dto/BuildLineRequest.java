package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;

public record BuildLineRequest(@NotNull UUID productId, @Min(1) @Max(8) int quantity) {

    public BuildLine toLine() {
        return new BuildLine(productId, quantity);
    }
}
