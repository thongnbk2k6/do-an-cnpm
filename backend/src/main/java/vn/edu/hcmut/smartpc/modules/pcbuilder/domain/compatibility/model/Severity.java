package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

public enum Severity {
    BLOCKING(0),
    WARNING(1),
    SUGGESTION(2);

    private final int order;

    Severity(int order) {
        this.order = order;
    }

    public int order() {
        return order;
    }
}
