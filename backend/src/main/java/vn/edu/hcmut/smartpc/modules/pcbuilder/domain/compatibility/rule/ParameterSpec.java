package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.Objects;

public record ParameterSpec(
    String key,
    long min,
    long max,
    long defaultValue,
    String label
) {
    
    public ParameterSpec {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(label, "label");
        if (min > max) {
            throw new IllegalArgumentException("min > max for parameter " + key);
        }
        if (defaultValue < min || defaultValue > max) {
            throw new IllegalArgumentException("default outside range for parameter " + key);
        }
    }
}
