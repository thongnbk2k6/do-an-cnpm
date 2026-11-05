package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildValidity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;

public final class BuildValidityEvaluator {

    public BuildValidity evaluate(CompletenessResult completeness, CompatibilityReport compatibility) {
        boolean valid = completeness.complete() && !compatibility.hasBlocking();
        boolean fullyVerified = valid && !completeness.hasMissingData() && !compatibility.hasMissingData();
        return new BuildValidity(valid, fullyVerified);
    }
}
