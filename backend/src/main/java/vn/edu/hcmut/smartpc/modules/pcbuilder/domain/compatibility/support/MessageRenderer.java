package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MessageRenderer {

    private static final Logger LOG = Logger.getLogger(MessageRenderer.class.getName());
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-zA-Z][a-zA-Z0-9_]*)}");

    private MessageRenderer() {
    }

    public static String render(String template, Map<String, ?> params) {
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(params, "params");
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder(template.length() + 32);
        while (matcher.find()) {
            Object value = params.get(matcher.group(1));
            String replacement;
            if (value == null) {
                LOG.log(Level.WARNING, "Message template placeholder has no value: {0}", matcher.group(1));
                replacement = matcher.group(0);
            } else {
                replacement = String.valueOf(value);
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    public static Set<String> placeholders(String template) {
        Objects.requireNonNull(template, "template");
        Matcher matcher = PLACEHOLDER.matcher(template);
        Set<String> names = new LinkedHashSet<>();
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }
}