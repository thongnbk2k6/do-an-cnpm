package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record RuleTypeDescriptor(
        String ruleCode,
        String displayName,
        String description,
        Severity defaultSeverity,
        boolean mandatory,
        Set<String> placeholders,
        List<ParameterSpec> parameterSpecs,
        String defaultMessageTemplate,
        String defaultSuggestedAction) {

    public RuleTypeDescriptor {
        Objects.requireNonNull(ruleCode, "ruleCode");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(defaultSeverity, "defaultSeverity");
        placeholders = Set.copyOf(placeholders);
        parameterSpecs = List.copyOf(parameterSpecs);
        Objects.requireNonNull(defaultMessageTemplate, "defaultMessageTemplate");
        Objects.requireNonNull(defaultSuggestedAction, "defaultSuggestedAction");
    }

    public Optional<ParameterSpec> parameter(String key) {
        return parameterSpecs.stream().filter(spec -> spec.key().equals(key)).findFirst();
    }
}