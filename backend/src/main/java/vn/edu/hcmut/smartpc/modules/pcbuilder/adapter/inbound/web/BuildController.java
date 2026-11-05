package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildAlternativesRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildAlternativesResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildEvaluationResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.EvaluateBuildRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationUseCase;

@RestController
@RequestMapping("/api/v1/builds")
public class BuildController {

    private final BuildEvaluationUseCase evaluation;

    public BuildController(BuildEvaluationUseCase evaluation) {
        this.evaluation = Objects.requireNonNull(evaluation, "evaluation");
    }

    @PostMapping("/validations")
    public BuildEvaluationResponse validate(@Valid @RequestBody EvaluateBuildRequest request) {
        return BuildWebMapper.toResponse(evaluation.evaluate(BuildWebMapper.toLines(request.lines()),
                request.targetBudgetVnd()));
    }

    @PostMapping("/alternatives")
    public BuildAlternativesResponse alternatives(@Valid @RequestBody BuildAlternativesRequest request) {
        int limit = request.limit() == null ? 5 : request.limit();
        return BuildWebMapper.toAlternatives(evaluation.alternatives(BuildWebMapper.toLines(request.lines()),
                request.productId(), request.targetBudgetVnd(), limit));
    }
}
