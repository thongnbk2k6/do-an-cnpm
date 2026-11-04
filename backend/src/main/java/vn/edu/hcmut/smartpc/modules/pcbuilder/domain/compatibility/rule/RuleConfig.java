package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.MessageRenderer;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

public final class RuleConfig {
    
    public static final int MAX_TEXT_LENGTH = 500;

    private final UUID id;
    private final RuleTypeDescriptor type;
    private final Severity severity;
    private final boolean active;
    private final RuleParameters parameters;
    private final String messageTemplate;
    private final String suggestedAction;
    private final long version;
    private final Instant updatedAt;
    
    private RuleConfig(UUID id, RuleTypeDescriptor type, Severity severity, boolean active, RuleParameters parameters, 
            String messageTemplate, String suggestedAction, long version, Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.type = Objects.requireNonNull(type, "type");
        this.severity = Objects.requireNonNull(severity, "severity");
        this.active = active;
        this.parameters = Objects.requireNonNull(parameters, "parameters");
        this.messageTemplate = messageTemplate;
        this.suggestedAction = suggestedAction;
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        this.version = version;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
        checkInvariants(type, active, messageTemplate, suggestedAction);
    }

    public static RuleConfig create(UUID id, RuleTypeDescriptor type, Severity severity, boolean active, 
            Map<String, Object> parameters, String messageTemplate, String suggestedAction, Instant now
    ) {
        return new RuleConfig(id, type, severity, active, RuleParameters.validate(type, parameters), 
                messageTemplate, suggestedAction, 0L, now);
    }

    public static RuleConfig restore(UUID id, RuleTypeDescriptor type, Severity severity, boolean active, 
            Map<String, Object> parameters, String messageTemplate, String suggestedAction, long version, Instant now
    ) {
        return new RuleConfig(id, type, severity, active, RuleParameters.validate(type, parameters), 
                messageTemplate, suggestedAction, version, now);
    }

    private static void checkInvariants(RuleTypeDescriptor type, boolean active, String messageTemplate, String suggestedAction) {
        if (type.mandatory() && !active) {
            throw new DomainException(RuleErrorCode.RULE_MANDATORY_CANNOT_DISABLE, 
                    "Mandatory rule that cannot be disabled: " + type.ruleCode(),
                    Map.of("ruleCode", type.ruleCode()));
        }
        requireText(messageTemplate, "messageTemplate");
        requireText(suggestedAction, "suggestedAction");

        Set<String> unknown = MessageRenderer.placeholders(messageTemplate);
        unknown.removeAll(type.placeholders());
        if (!unknown.isEmpty()) {
            throw new DomainException(RuleErrorCode.RULE_TEMPLATE_INVALID, 
                    "Unsupported placeholder template: " + unknown,
                    Map.of("unknownPlaceholders", List.copyOf(unknown)));
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank() || value.length() > MAX_TEXT_LENGTH) {
            throw new DomainException(RuleErrorCode.RULE_TEMPLATE_INVALID, 
                    field + " must be between 1 and " + MAX_TEXT_LENGTH + " character long",
                    Map.of("field", field));
        }
    }

    public UUID id() {
        return id;
    }

    public RuleTypeDescriptor type() {
        return type;
    }

    public String ruleCode() {
        return type.ruleCode();
    }

    public Severity severity() {
        return severity;
    }

    public boolean active() {
        return active;
    }

    public RuleParameters parameters() {
        return parameters;
    }

    public String messageTemplate() {
        return messageTemplate;
    }

    public String suggestedAction() {
        return suggestedAction;
    }

    public long version() {
        return version;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
