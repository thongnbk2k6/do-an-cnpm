package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.ErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.ErrorKind;

public enum RuleErrorCode implements ErrorCode {
    RULE_NOT_FOUND(ErrorKind.NOT_FOUND),
    RULE_TEST_CASE_NOT_FOUND(ErrorKind.NOT_FOUND),
    RULE_PARAMETERS_INVALID(ErrorKind.INVALID),
    RULE_TEST_CASE_INVALID(ErrorKind.INVALID),
    RULE_TEMPLATE_INVALID(ErrorKind.INVALID),
    RULE_CONCURRENT_UPDATE(ErrorKind.CONFLICT),
    RULE_MANDATORY_CANNOT_DISABLE(ErrorKind.RULE_VIOLATION),
    RULE_TESTS_FAILING(ErrorKind.RULE_VIOLATION);

    private final ErrorKind kind;

    RuleErrorCode(ErrorKind kind) {
        this.kind = kind;
    }

    @Override
    public ErrorKind kind() {
        return kind;
    }
}
