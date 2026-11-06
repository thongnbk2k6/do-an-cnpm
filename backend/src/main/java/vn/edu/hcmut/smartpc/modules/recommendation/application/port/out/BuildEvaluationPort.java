package vn.edu.hcmut.smartpc.modules.recommendation.application.port.out;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildEvaluation;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;

public interface BuildEvaluationPort {

    BuildEvaluation evaluate(List<CandidateLine> lines, long budgetVnd);
}
