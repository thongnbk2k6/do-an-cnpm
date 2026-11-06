package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;

/**
 * Nạp golden cases của một rule.
 */
public interface GoldenCaseSourcePort {

    enum Tag { NORMAL, EDGE, FAILURE, MISSING_DATA }

    /** Case parameters override the candidate rule parameters only for this golden scenario. */
    record GoldenCase(String name, BuildSnapshot payload, List<ExpectedFinding> expectedFindings,
                      Map<String, Long> parameters, Tag tag) {

        public GoldenCase {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(payload, "payload");
            expectedFindings = List.copyOf(expectedFindings);
            parameters = Map.copyOf(parameters);
            Objects.requireNonNull(tag, "tag");
        }

        public GoldenCase(String name, BuildSnapshot payload, List<ExpectedFinding> expectedFindings) {
            this(name, payload, expectedFindings, Map.of(), Tag.NORMAL);
        }
    }

    /** Missing, empty or malformed built-in suites are errors, never an optional empty result. */
    List<GoldenCase> goldenCasesOf(String ruleCode);
}
