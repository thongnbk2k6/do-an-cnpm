package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;
import java.util.UUID;

public interface BuildEvaluationUseCase {

    BuildEvaluationView evaluate(List<BuildLine> lines, Long targetBudgetVnd);

    List<AlternativeEvaluationView> alternatives(List<BuildLine> lines, UUID productId,
                                                 Long targetBudgetVnd, int limit);
}
