package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.Objects;
import java.util.UUID;

public record BuildLine(UUID productId, int quantity) {

    public BuildLine {
        Objects.requireNonNull(productId, "productId");
    }
}
