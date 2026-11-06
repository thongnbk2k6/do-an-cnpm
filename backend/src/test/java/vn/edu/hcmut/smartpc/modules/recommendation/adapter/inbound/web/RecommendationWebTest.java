package vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithSecurityContextTestExecutionListener;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextTestExecutionListener;
import org.springframework.test.context.web.ServletTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.edu.hcmut.smartpc.configuration.SecurityConfiguration;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.*;
import vn.edu.hcmut.smartpc.modules.recommendation.application.service.RecommendationService;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.*;
import vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.*;

@WebMvcTest(controllers = RecommendationController.class)
@Import({SecurityConfiguration.class, RecommendationWebTest.DataConfiguration.class})
@TestExecutionListeners(listeners = {ServletTestExecutionListener.class, DependencyInjectionTestExecutionListener.class,
        DirtiesContextTestExecutionListener.class, WithSecurityContextTestExecutionListener.class}, inheritListeners = false)
class RecommendationWebTest {
    private static final String ROOT = "/api/v1/recommendation-requests";
    private static final String GUIDED = "{\"mode\":\"GUIDED\",\"guidedValues\":{\"budgetVnd\":20000000}}";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @TestConfiguration(proxyBeanMethods = false)
    static class DataConfiguration {
        @Bean RecommendationService recommendationService() {
            AiRecommenderPort unavailableAi = new AiRecommenderPort() {
                public Constraints extractConstraints(String prompt) { throw new AiUnavailableException("AI unavailable"); }
                public AiProposal recommend(Constraints constraints, CandidatePool pool) { throw new AiUnavailableException("AI unavailable"); }
            };
            return new RecommendationService(new FakeRepository(), unavailableAi, budget -> catalog(),
                    new FakeEvaluation(), new FakeUnitOfWork(), UUID::randomUUID, Clock.systemUTC());
        }
    }

    @Test
    void guestCanCreateAndReadOnlyWithTheIssuedToken() throws Exception {
        var response = mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON).content(GUIDED))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.status").value("NEEDS_CONFIRMATION")).andReturn().getResponse();
        String location = response.getHeader("Location");
        String token = response.getHeader(GuestAccess.HEADER);
        assertThat(token).hasSize(64);
        mvc.perform(get(location)).andExpect(status().isNotFound());
        mvc.perform(get(location).header(GuestAccess.HEADER, "a".repeat(64))).andExpect(status().isNotFound());
        mvc.perform(get(location).header(GuestAccess.HEADER, token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.constraints.budgetVnd").value(20_000_000));
        mvc.perform(post(location + "/confirmations").header(GuestAccess.HEADER, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"constraints\":{\"budgetVnd\":25000000}}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FALLBACK"))
                .andExpect(jsonPath("$.constraints.budgetVnd").value(25_000_000));
        mvc.perform(post(location + "/guided-fallback").header(GuestAccess.HEADER, token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.prefill.budgetVnd").value(25_000_000));
    }

    @Test
    void jwtPrincipalSetsTheOwnerAndOtherUsersCannotReadOrChangeTheRequest() throws Exception {
        UUID owner = UUID.randomUUID();
        var response = mvc.perform(post(ROOT).with(customer(owner)).contentType(MediaType.APPLICATION_JSON).content(GUIDED))
                .andExpect(status().isCreated()).andExpect(header().doesNotExist(GuestAccess.HEADER)).andReturn().getResponse();
        String location = response.getHeader("Location");
        mvc.perform(get(location).with(customer(owner))).andExpect(status().isOk());
        mvc.perform(get(location).with(customer(UUID.randomUUID()))).andExpect(status().isNotFound());
        mvc.perform(post(location + "/guided-fallback").with(customer(UUID.randomUUID())))
                .andExpect(status().isNotFound());
        mvc.perform(get(location)).andExpect(status().isNotFound());
    }

    @Test
    void promptFailureReturns200AndPreservesInput() throws Exception {
        mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PROMPT\",\"prompt\":\"Quiet office PC\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FALLBACK"))
                .andExpect(jsonPath("$.prompt").value("Quiet office PC"));
    }

    @Test
    void missingBudgetIs422AndPrematureRefinementIs409() throws Exception {
        UUID owner = UUID.randomUUID();
        String location = mvc.perform(post(ROOT).with(customer(owner)).contentType(MediaType.APPLICATION_JSON).content(GUIDED))
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(post(location + "/confirmations").with(customer(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"constraints\":{}}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("RECOMMENDATION_CONSTRAINT_MISSING"))
                .andExpect(jsonPath("$.message").value("Cần cung cấp ngân sách trước khi gợi ý cấu hình."));
        mvc.perform(post(location + "/refinements").with(customer(owner)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"constraints\":{\"budgetVnd\":20000000}}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("RECOMMENDATION_INVALID_STATE"));
    }

    @Test
    void invalidRequestBodiesAndIdsAreRejected() throws Exception {
        mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].message").value("Thông tin này không được để trống."));
        mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON).content("{\"mode\":\"INVALID\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_JSON"));
        for (long budget : List.of(0L, 1_000_000_001L)) {
            mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"mode\":\"GUIDED\",\"guidedValues\":{\"budgetVnd\":" + budget + "}}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"GUIDED\",\"guidedValues\":{\"priorities\":[\"ACCESSORY\"]}}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ROOT + "/invalid-id")).andExpect(status().isBadRequest());
    }

    private static RequestPostProcessor customer(UUID id) {
        return jwt().jwt(token -> token.subject(id.toString()).claim("roles", List.of("CUSTOMER")));
    }
}
