package com.example.backend.security;

import com.example.backend.controller.SepayIpnController;
import com.example.backend.repository.UserRepository;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                                   UserRepository users) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Docker healthcheck gọi trong mạng nội bộ; Nginx chỉ chuyển /api/ nên không lộ ra ngoài.
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.POST, SepayIpnController.PATH).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/categories", "/api/v1/products", "/api/v1/products/*",
                                "/api/v1/combos", "/api/v1/combos/*", "/api/v1/flash-sales/current").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/ai/constraints", "/api/v1/ai/builds").permitAll()
                        // CRM tracking: khách chưa đăng nhập cũng được ghi (nếu đã đồng ý ở banner cookie).
                        .requestMatchers(HttpMethod.GET, "/api/v1/tracking/config").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/tracking/events").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/tracking/identify").hasRole("CUSTOMER")
                        // CRM: theo dõi sản phẩm + lựa chọn nhận email marketing
                        .requestMatchers("/api/v1/watches", "/api/v1/watches/**", "/api/v1/me/marketing", "/api/v1/me/addresses", "/api/v1/me/addresses/**").hasRole("CUSTOMER")
                        // CRM: hủy đăng ký 1 chạm từ link email (token HMAC thay cho đăng nhập)
                        .requestMatchers(HttpMethod.POST, "/api/v1/marketing/unsubscribe").permitAll()
                        .requestMatchers("/api/v1/admin/reports", "/api/v1/admin/reports/**", "/api/v1/admin/staff", "/api/v1/admin/staff/**", "/api/v1/admin/audit").hasRole("OWNER")
                        .requestMatchers("/api/v1/admin/**").hasAnyRole("STAFF", "OWNER")
                        // Theo EERD chỉ Customer có Cart/Order/PCBuild: tài khoản Staff/Owner không mua hàng được.
                        .requestMatchers("/api/v1/cart", "/api/v1/cart/**", "/api/v1/checkout/**",
                                "/api/v1/orders", "/api/v1/orders/**", "/api/v1/builds", "/api/v1/builds/**").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/combos/*/cart").hasRole("CUSTOMER")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        (request, response, ex) -> response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, users), UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
