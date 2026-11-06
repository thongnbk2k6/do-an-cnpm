package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.MessageRenderer;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

/**
 * Cấu hình một rule tương thích trong hệ thống (plan §3, §4.5).
 */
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

    public RuleConfig(UUID id, RuleTypeDescriptor type, Severity severity, boolean active, RuleParameters parameters,
                      String messageTemplate, String suggestedAction, long version, Instant updatedAt) {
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

    /** Constructor tiện lợi cho Admin & Unit Test khi không truyền sẵn descriptor. */
    public RuleConfig(UUID id, String ruleCode, String name, String description, String messageTemplate,
                      String suggestedAction, Severity defaultSeverity, boolean mandatory, boolean active,
                      Map<String, Long> parameters, long version, Instant updatedAt) {
        this(
                Objects.requireNonNull(id, "id"),
                new RuleTypeDescriptor(
                        ruleCode,
                        name != null ? name : ruleCode,
                        description != null ? description : "",
                        defaultSeverity != null ? defaultSeverity : Severity.BLOCKING,
                        mandatory || MandatoryRules.isMandatory(ruleCode),
                        Set.of(),
                        List.of(),
                        messageTemplate != null ? messageTemplate : "Thông báo mặc định",
                        suggestedAction != null ? suggestedAction : "Kiểm tra lại cấu hình quy tắc."
                ),
                defaultSeverity != null ? defaultSeverity : Severity.BLOCKING,
                active,
                RuleParameters.of(RuleParameters.validate(parameters)),
                messageTemplate != null ? messageTemplate : "Thông báo mặc định",
                suggestedAction != null ? suggestedAction : "Kiểm tra lại cấu hình quy tắc.",
                version,
                Objects.requireNonNull(updatedAt, "updatedAt")
        );
    }

    public static RuleConfig create(UUID id, RuleTypeDescriptor type, Severity severity, boolean active,
                                    Map<String, Object> parameters, String messageTemplate, String suggestedAction, Instant now) {
        return new RuleConfig(id, type, severity, active, RuleParameters.validate(type, parameters),
                messageTemplate, suggestedAction, 0L, now);
    }

    public static RuleConfig restore(UUID id, RuleTypeDescriptor type, Severity severity, boolean active,
                                     Map<String, Object> parameters, String messageTemplate, String suggestedAction, long version, Instant now) {
        return new RuleConfig(id, type, severity, active, RuleParameters.validate(type, parameters),
                messageTemplate, suggestedAction, version, now);
    }

    private static void checkInvariants(RuleTypeDescriptor type, boolean active, String messageTemplate, String suggestedAction) {
        if ((type.mandatory() || MandatoryRules.isMandatory(type.ruleCode())) && !active) {
            throw new DomainException(RuleErrorCode.RULE_MANDATORY_CANNOT_DISABLE,
                    "Không thể tắt quy tắc bắt buộc: " + type.ruleCode(),
                    Map.of("ruleCode", type.ruleCode()));
        }
        requireText(messageTemplate, "messageTemplate");
        requireText(suggestedAction, "suggestedAction");

        Set<String> unknown = MessageRenderer.placeholders(messageTemplate);
        unknown.removeAll(type.placeholders());
        if (!unknown.isEmpty() && !type.placeholders().isEmpty()) {
            throw new DomainException(RuleErrorCode.RULE_TEMPLATE_INVALID,
                    "Biến thay thế không được hỗ trợ trong mẫu thông báo: " + unknown,
                    Map.of("unknownPlaceholders", List.copyOf(unknown)));
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank() || value.length() > MAX_TEXT_LENGTH) {
            throw new DomainException(RuleErrorCode.RULE_TEMPLATE_INVALID,
                    field + " phải có từ 1 đến " + MAX_TEXT_LENGTH + " ký tự",
                    Map.of("field", field));
        }
    }

    public RuleConfig withParameters(Map<String, Long> newParameters, Instant now) {
        Objects.requireNonNull(newParameters, "newParameters");
        RuleParameters updatedParams;
        if (!type.parameterSpecs().isEmpty()) {
            Map<String, Object> objMap = new LinkedHashMap<>();
            newParameters.forEach(objMap::put);
            updatedParams = RuleParameters.validate(type, objMap);
        } else {
            updatedParams = RuleParameters.of(RuleParameters.validate(newParameters));
        }
        return new RuleConfig(id, type, severity, active, updatedParams, messageTemplate, suggestedAction, version, now);
    }

    public RuleConfig withActive(boolean newActive, Instant now) {
        if (!newActive && mandatory()) {
            throw new DomainException(RuleErrorCode.RULE_MANDATORY_CANNOT_DISABLE,
                    "Không thể tắt quy tắc bắt buộc " + ruleCode(),
                    Map.of("ruleCode", ruleCode()));
        }
        return new RuleConfig(id, type, severity, newActive, parameters, messageTemplate, suggestedAction, version, now);
    }

    public RuleConfig asActiveForTest() {
        if (active) {
            return this;
        }
        return new RuleConfig(id, type, severity, true, parameters, messageTemplate, suggestedAction, version, updatedAt);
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

    public String name() {
        return type.displayName();
    }

    public String description() {
        return type.description();
    }

    public Severity severity() {
        return severity;
    }

    public Severity defaultSeverity() {
        return severity;
    }

    public boolean mandatory() {
        return type.mandatory() || MandatoryRules.isMandatory(type.ruleCode());
    }

    public boolean active() {
        return active;
    }

    public RuleParameters parameters() {
        return parameters;
    }

    public RuleParameters ruleParameters() {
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
