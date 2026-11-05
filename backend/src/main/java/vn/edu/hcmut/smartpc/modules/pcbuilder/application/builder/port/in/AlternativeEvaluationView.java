package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.Objects;

public record AlternativeEvaluationView(AlternativeProductView product, BuildEvaluationView evaluation) {

    public AlternativeEvaluationView {
        Objects.requireNonNull(product, "product");
        Objects.requireNonNull(evaluation, "evaluation");
    }
}
