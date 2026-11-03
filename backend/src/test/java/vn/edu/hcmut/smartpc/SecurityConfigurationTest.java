package vn.edu.hcmut.smartpc;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hcmut.smartpc.modules.identity.application.port.out.AccessTokenIssuer;
import vn.edu.hcmut.smartpc.modules.identity.domain.Customer;
import vn.edu.hcmut.smartpc.modules.identity.domain.Role;
import vn.edu.hcmut.smartpc.modules.identity.domain.Staff;
import vn.edu.hcmut.smartpc.shared.security.CurrentUser;
import vn.edu.hcmut.smartpc.shared.security.JwtProperties;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Luật truy cập của SecurityConfiguration; các route nghiệp vụ chưa có controller nên trả 404 khi đã qua lớp bảo mật. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityConfigurationTest {
    @Autowired MockMvc mvc;
    @Autowired AccessTokenIssuer tokenIssuer;
    @Autowired JwtEncoder jwtEncoder;
    @Autowired JwtDecoder jwtDecoder;

    @Test void healthIsPublicAndDoesNotExposeDetails() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test void authEndpointsArePublic() throws Exception {
        for (String path : List.of("/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh")) {
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotIn(401, 403));
        }
    }

    @Test void protectedApiWithoutTokenReturnsJsonUnauthenticated() throws Exception {
        mvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test void plannedCatalogAndProviderRoutesAreNotAccidentallyPublic() throws Exception {
        mvc.perform(get("/api/v1/products")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/integrations/payments/vnpay/ipn")).andExpect(status().isUnauthorized());
    }

    @Test void routesOutsideApiAreDenied() throws Exception {
        mvc.perform(get("/internal/anything")).andExpect(status().isUnauthorized());
    }

    @Test void validCustomerTokenPassesAuthentication() throws Exception {
        mvc.perform(get("/api/v1/does-not-exist").header("Authorization", bearer(customerToken())))
                .andExpect(status().isNotFound());
    }

    @Test void tamperedTokenIsRejected() throws Exception {
        mvc.perform(get("/api/v1/me").header("Authorization", bearer(customerToken() + "x")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test void expiredTokenIsRejected() throws Exception {
        Instant past = Instant.now().minus(Duration.ofHours(2));
        var claims = JwtClaimsSet.builder()
                .issuer(JwtProperties.ISSUER).subject(UUID.randomUUID().toString())
                .issuedAt(past).expiresAt(past.plus(Duration.ofMinutes(15)))
                .claim(CurrentUser.ROLES_CLAIM, List.of("CUSTOMER")).build();
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        mvc.perform(get("/api/v1/me").header("Authorization", bearer(expired)))
                .andExpect(status().isUnauthorized());
    }

    @Test void customerCannotAccessAdminRoutes() throws Exception {
        mvc.perform(get("/api/v1/admin/orders").header("Authorization", bearer(customerToken())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test void staffAndOwnerCanAccessAdminRoutes() throws Exception {
        for (Role role : List.of(Role.STAFF, Role.OWNER)) {
            Staff staff = new Staff(UUID.randomUUID(), role + "@example.com", "Staff", "hash", role, true, Set.of());
            mvc.perform(get("/api/v1/admin/orders").header("Authorization", bearer(tokenIssuer.issue(staff).value())))
                    .andExpect(status().isNotFound());
        }
    }

    @Test void issuedTokenCarriesUserIdRolesAndFifteenMinuteExpiry() {
        Customer customer = Customer.register("claims@example.com", "An", "hash", null);
        var issued = tokenIssuer.issue(customer);
        var jwt = jwtDecoder.decode(issued.value());

        assertThat(CurrentUser.from(jwt).id()).isEqualTo(customer.getId());
        assertThat(CurrentUser.from(jwt).hasRole("CUSTOMER")).isTrue();
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwt.getExpiresAt()).isEqualTo(issued.expiresAt().truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
    }

    private String customerToken() {
        return tokenIssuer.issue(Customer.register("c-" + UUID.randomUUID() + "@example.com", "An", "hash", null)).value();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
