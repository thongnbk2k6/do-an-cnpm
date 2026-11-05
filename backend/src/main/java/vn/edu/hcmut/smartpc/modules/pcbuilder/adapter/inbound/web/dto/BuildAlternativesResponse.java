package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record BuildAlternativesResponse(List<AlternativeResponse> alternatives) {

    public BuildAlternativesResponse {
        alternatives = List.copyOf(alternatives);
    }

    public record AlternativeResponse(UUID productId, ProductCategory category, String name, long unitPriceVnd,
                                      int availableQuantity, BuildEvaluationResponse evaluation) {
    }
}
