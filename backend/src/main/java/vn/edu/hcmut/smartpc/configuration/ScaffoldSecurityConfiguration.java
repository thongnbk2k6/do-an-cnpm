package vn.edu.hcmut.smartpc.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import vn.edu.hcmut.smartpc.shared.web.ApiError;

/** Fail-closed scaffold policy. This is NOT a completed authentication implementation. */
@Configuration
public class ScaffoldSecurityConfiguration {
    @Bean
    SecurityFilterChain scaffoldSecurity(HttpSecurity http, ObjectMapper mapper) throws Exception {
        return http
                // All business routes are denied. Revisit CSRF when token/cookie transport is decided.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, error) -> {
                            response.setStatus(401);
                            response.setContentType("application/json");
                            response.setCharacterEncoding("UTF-8");
                            mapper.writeValue(response.getWriter(), ApiError.of(
                                    "AUTH_NOT_IMPLEMENTED", "Xác thực và API nghiệp vụ chưa được triển khai."));
                        })
                        .accessDeniedHandler((request, response, error) -> {
                            response.setStatus(403);
                            response.setContentType("application/json");
                            response.setCharacterEncoding("UTF-8");
                            mapper.writeValue(response.getWriter(), ApiError.of("FORBIDDEN", "Không có quyền truy cập."));
                        }))
                .build();
    }
}
