package vn.edu.hcmut.smartpc.modules.recommendation.configuration;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "smartpc.recommendation.ai")
public record AiClientProperties(
        @DefaultValue("") String baseUrl,
        @DefaultValue("PT0.5S") Duration connectTimeout,
        @DefaultValue("PT1.5S") Duration totalTimeout,
        @DefaultValue("") String apiKey) {
    public AiClientProperties {
        if (connectTimeout == null || connectTimeout.isNegative() || connectTimeout.isZero()
                || totalTimeout == null || totalTimeout.isNegative() || totalTimeout.isZero()) {
            throw new IllegalArgumentException("AI timeouts must be positive");
        }
        baseUrl = baseUrl == null ? "" : baseUrl.strip();
        if (!baseUrl.isEmpty()) {
            java.net.URI uri = java.net.URI.create(baseUrl);
            if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                    || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getQuery() != null || uri.getFragment() != null) {
                throw new IllegalArgumentException("AI base URL must be an HTTP(S) service URL");
            }
        }
    }
}
