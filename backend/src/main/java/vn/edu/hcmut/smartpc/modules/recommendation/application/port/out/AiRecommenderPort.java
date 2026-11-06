package vn.edu.hcmut.smartpc.modules.recommendation.application.port.out;

import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiProposal;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;

public interface AiRecommenderPort {

    Constraints extractConstraints(String prompt);

    AiProposal recommend(Constraints constraints, CandidatePool pool);
}
