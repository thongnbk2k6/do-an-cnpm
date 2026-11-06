package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import vn.edu.hcmut.smartpc.SmartPcApplication;

/** Kiểm tra ứng dụng từ chối khởi động khi thiếu cấu hình của rule bắt buộc trong PostgreSQL. */
@Testcontainers
class RuleRegistryStartupFailureIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void missingRequiredRuleConfigurationStopsApplicationStartup() {
        assertThatThrownBy(() -> {
            try (var context = new SpringApplicationBuilder(SmartPcApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .run(
                            "--server.port=0",
                            "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                            "--spring.datasource.username=" + POSTGRES.getUsername(),
                            "--spring.datasource.password=" + POSTGRES.getPassword(),
                            "--spring.flyway.locations=classpath:db/migration,classpath:db/test-broken",
                            "--app.security.jwt.secret=0123456789abcdef0123456789abcdef")) {
                throw new AssertionError("Application startup should fail for an incomplete rule catalog");
            }
        }).satisfies(failure -> assertThat(messageChain(failure))
                .contains("Startup blocked: rule configuration is inconsistent")
                .contains("Missing configuration for rule GPU_LENGTH"));
    }

    private static String messageChain(Throwable failure) {
        StringBuilder messages = new StringBuilder();
        for (Throwable current = failure; current != null; current = current.getCause()) {
            if (current.getMessage() != null) {
                messages.append(current.getMessage()).append(" | ");
            }
        }
        return messages.toString();
    }
}
