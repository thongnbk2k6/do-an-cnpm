package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

public final class RuleParameters {
    
    private final Map<String, Long> values;

    private RuleParameters(Map<String, Long> values) {
        this.values = Collections.unmodifiableMap(new TreeMap<>(values));
    }

    public static RuleParameters defaults(RuleTypeDescriptor descriptor) {
        Objects.requireNonNull(descriptor, "descriptor");
        Map<String, Long> defaults = new TreeMap<>();
        for (ParameterSpec spec : descriptor.parameterSpecs()) {
            defaults.put(spec.key(), spec.defaultValue());
        }
        return new RuleParameters(defaults);
    }

    public static RuleParameters validate(RuleTypeDescriptor descriptor, Map<String, Object> raw) {
        Objects.requireNonNull(descriptor, "descriptor");
        Objects.requireNonNull(raw, "raw");

        Map<String, Long> merged = new TreeMap<>();
        for (ParameterSpec spec : descriptor.parameterSpecs()) {
            merged.put(spec.key(), spec.defaultValue());
        }
        raw.forEach((key, value) -> {
            ParameterSpec spec = descriptor.parameter(key).orElseThrow(() -> invalid(descriptor.ruleCode(), key, "not supported"));
            merged.put(key, toBoundedLong(descriptor.ruleCode(), spec, value));
        });

        return new RuleParameters(merged);
    }

    public long get(String specKey) {
        return values.get(specKey).longValue();
    }

    private static long toBoundedLong(String ruleCode, ParameterSpec spec, Object value) {
        if (!(value instanceof Integer || value instanceof Long)) {
            throw invalid(ruleCode, spec.key(), "not a integer");
        }
        long number = ((Number) value).longValue();
        if (number < spec.min() || number > spec.max()) {
            throw invalid(ruleCode, spec.key(), "must be within " + spec.min() + ".." + spec.max());
        }
        return number;
    }

    private static DomainException invalid(String ruleCode, String key, String reason) {
        return new DomainException(
                RuleErrorCode.RULE_PARAMETERS_INVALID,
                "Parameter " + key + " of rule " + ruleCode + " " + reason,
                Map.of("ruleCode", ruleCode, "parameter", key));
    }

    @Override 
    public boolean equals(Object o) {
        return o instanceof RuleParameters other && values.equals(other.values);
    }

    @Override 
    public int hashCode() {
        return values.hashCode();
    }
}
