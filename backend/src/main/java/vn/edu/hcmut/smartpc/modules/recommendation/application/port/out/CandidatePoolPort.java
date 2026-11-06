package vn.edu.hcmut.smartpc.modules.recommendation.application.port.out;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.PoolProduct;

public interface CandidatePoolPort {

    List<PoolProduct> loadProducts(long budgetVnd);
}
