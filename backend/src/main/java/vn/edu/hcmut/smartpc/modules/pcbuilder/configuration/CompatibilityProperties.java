package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Cấu hình kiểm tra tích hợp spec key giữa PC Builder và Catalog. */
@ConfigurationProperties(prefix = "app.compatibility")
public record CompatibilityProperties(@DefaultValue("false") boolean specKeyCheckStrict) {
}
