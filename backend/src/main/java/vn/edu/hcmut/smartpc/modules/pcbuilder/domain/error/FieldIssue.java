package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error;

import java.util.Objects;

public record FieldIssue(String field, String message) {

    public FieldIssue {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(message, "message");
    }
}
