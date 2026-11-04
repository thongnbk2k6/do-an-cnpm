package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;

/**
 * Finding để test runner so sánh: chỉ xét loại và mức độ, không xét câu chữ.
 */
public record ExpectedFinding(FindingKind kind, Severity severity) {
}
