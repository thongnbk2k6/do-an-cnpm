package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithSecurityContextTestExecutionListener;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextTestExecutionListener;
import org.springframework.test.context.web.ServletTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;
import vn.edu.hcmut.smartpc.configuration.SecurityConfiguration;
import vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.PcBuilderWebConfiguration;
import vn.edu.hcmut.smartpc.shared.web.GlobalExceptionHandler;

@SpringBootTest(classes = PcBuilderWebInfrastructureTest.TestApplication.class,
        properties = "management.endpoints.web.exposure.include=health,metrics")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@TestExecutionListeners(listeners = {ServletTestExecutionListener.class, DependencyInjectionTestExecutionListener.class,
        DirtiesContextTestExecutionListener.class, WithSecurityContextTestExecutionListener.class}, inheritListeners = false)
class PcBuilderWebInfrastructureTest {
    private static final String ROOT = "/api/v1/builds/_probe";
    private static final String METRIC = "/actuator/metrics/pcbuilder.compatibility.rule.failures";

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = DataSourceAutoConfiguration.class)
    @Import({SecurityConfiguration.class, PcBuilderWebConfiguration.class, BuilderExceptionHandler.class, GlobalExceptionHandler.class,
            ProbeController.class})
    static class TestApplication {
        @Bean Counter ruleFailures(MeterRegistry registry) {
            return registry.counter("pcbuilder.compatibility.rule.failures");
        }
    }

    @RestController
    @RequestMapping(ROOT)
    static class ProbeController {
        @GetMapping("/failure")
        void failure() {
            throw new IllegalStateException("Simulated internal diagnostic");
        }

        @GetMapping("/customer")
        @PreAuthorize("hasRole('CUSTOMER')")
        void customer() {}

        @PostMapping("/input")
        void input(@Valid @RequestBody Input input) {}

        @GetMapping("/id/{id}")
        void id(@PathVariable UUID id) {}
    }

    record Input(@NotBlank String name) {}

    @Autowired MockMvc mvc;

    @Test
    void unexpectedErrorsAreSanitizedAndCorrelatedWithoutLeakingThreadContext(CapturedOutput output) throws Exception {
        MDC.put("requestId", "outer-context");
        try {
            var response = mvc.perform(get(ROOT + "/failure").with(jwt()))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                    .andExpect(jsonPath("$.message").value("Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau."))
                    .andExpect(jsonPath("$.details").isArray())
                    .andExpect(jsonPath("$.timestamp").exists()).andReturn().getResponse();
            String requestId = response.getHeader("X-Request-ID");
            assertThat(UUID.fromString(requestId).toString()).isEqualTo(requestId);
            assertThat(response.getContentAsString()).doesNotContain("Simulated internal diagnostic", "IllegalStateException");
            assertThat(output.getAll()).contains("requestId=" + requestId, "Simulated internal diagnostic");
            assertThat(MDC.get("requestId")).isEqualTo("outer-context");
        } finally {
            MDC.remove("requestId");
        }
    }

    @Test
    void inputAndSecurityFailuresKeepTheirStatusAndErrorEnvelope() throws Exception {
        mvc.perform(post(ROOT + "/input").with(jwt()).header("Accept-Language", "en-US")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Dữ liệu đầu vào không hợp lệ."))
                .andExpect(jsonPath("$.details[0].message").value("Thông tin này không được để trống."));
        mvc.perform(post(ROOT + "/input").with(jwt()).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_JSON"))
                .andExpect(jsonPath("$.message").value("Nội dung JSON không hợp lệ."));
        mvc.perform(get(ROOT + "/id/not-a-uuid").with(jwt()))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(get(ROOT + "/customer"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.message").value("Bạn cần đăng nhập để thực hiện thao tác này."))
                .andExpect(header().exists("X-Request-ID"));
        mvc.perform(get(ROOT + "/customer").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STAFF"))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.message").value("Bạn không có quyền thực hiện thao tác này."))
                .andExpect(header().exists("X-Request-ID"));
        mvc.perform(get("/api/v1/admin/compatibility-rules"))
                .andExpect(status().isUnauthorized()).andExpect(header().exists("X-Request-ID"));
        assertThat(MDC.get("requestId")).isNull();
    }

    @Test
    void diagnosticMetricsAreOnlyReadableByStaffAndOwner() throws Exception {
        mvc.perform(get(METRIC)).andExpect(status().isUnauthorized());
        mvc.perform(get(METRIC).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
                .andExpect(status().isForbidden());
        for (String role : new String[] {"STAFF", "OWNER"}) {
            mvc.perform(get(METRIC).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("pcbuilder.compatibility.rule.failures"))
                    .andExpect(header().doesNotExist("X-Request-ID"));
        }
    }
}
