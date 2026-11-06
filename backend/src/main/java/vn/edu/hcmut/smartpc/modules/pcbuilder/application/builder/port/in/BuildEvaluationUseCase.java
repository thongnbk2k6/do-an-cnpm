package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;

public interface BuildEvaluationUseCase {

    BuildEvaluationView evaluate(List<BuildLine> lines, Long targetBudgetVnd);

}
