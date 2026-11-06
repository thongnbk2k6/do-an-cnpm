package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.BuilderRegressionFixtures.*;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.NOW;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithSecurityContextTestExecutionListener;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextTestExecutionListener;
import org.springframework.test.context.web.ServletTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.edu.hcmut.smartpc.configuration.SecurityConfiguration;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.BuildDemandPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.PCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.BuilderConfiguration;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.DirectUnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.FakeCatalog;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.InMemoryPCBuildRepository;

/** Real Spring wiring, security, use cases and rules; only external data boundaries are stubbed. */
@WebMvcTest(controllers = BuildController.class,
        properties = "app.security.jwt.secret=pcbuilder-web-regression-test-secret-32-bytes")
@Import({BuilderConfiguration.class, SecurityConfiguration.class, BuildAlternativesWebTest.DataConfiguration.class})
// This slice uses real beans and in-memory ports, so it needs no Mockito listener or JVM agent.
@TestExecutionListeners(listeners = {ServletTestExecutionListener.class, DependencyInjectionTestExecutionListener.class,
        DirtiesContextTestExecutionListener.class, WithSecurityContextTestExecutionListener.class}, inheritListeners = false)
class BuildAlternativesWebTest {
    private static final UUID OWNER = id(7000);
    private static final UUID BUILD_ID = id(7100);

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @TestConfiguration(proxyBeanMethods = false)
    static class DataConfiguration {
        @Bean CheckCompatibilityUseCase checkCompatibilityUseCase() {
            return realCompatibility();
        }

        @Bean ProductCatalogPort productCatalogPort() {
            List<ProductView> products = new ArrayList<>(completeCatalog());
            products.add(product(7, ProductCategory.CPU, 300, 10, products.get(0).specs()));
            products.add(withSpec(product(8, ProductCategory.CPU, 200, 10, products.get(0).specs()), "socket", "AM4"));
            for (int n = 100; n < 105; n++) {
                products.add(product(n, ProductCategory.MEMORY, n, 10,
                        Map.of("memory_type", "DDR4", "modules", "1", "capacity_gb", "16")));
            }
            products.add(product(105, ProductCategory.MEMORY, 105, 10, products.get(2).specs()));
            return new FakeCatalog(products);
        }

        @Bean PCBuildRepository pcBuildRepository() {
            PCBuild saved = PCBuild.create(BUILD_ID, OWNER, "Test PC", 2_000L, NOW);
            List<ProductView> products = completeCatalog();
            for (BuildLine line : completeLines()) {
                ProductView product = products.stream().filter(p -> p.id().equals(line.productId())).findFirst().orElseThrow();
                saved.addItem(product.id(), product.category(), line.quantity(), NOW);
            }
            InMemoryPCBuildRepository repository = new InMemoryPCBuildRepository();
            repository.save(saved);
            return repository;
        }

        @Bean UnitOfWork unitOfWork() {
            return new DirectUnitOfWork();
        }

        @Bean BuildDemandPort buildDemandPort() {
            return (from, to, limit) -> List.of();
        }
    }

    @Test
    void guestGetsCompatibleAlternativesForAnIncompleteBuild() throws Exception {
        mvc.perform(post("/api/v1/builds/alternatives").contentType(MediaType.APPLICATION_JSON)
                        .content(request(List.of(new BuildLine(id(1), 1), new BuildLine(id(2), 1)), id(1), 5)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alternatives.length()").value(1))
                .andExpect(jsonPath("$.alternatives[0].productId").value(id(7).toString()))
                .andExpect(jsonPath("$.alternatives[0].evaluation.complete").value(false))
                .andExpect(jsonPath("$.alternatives[0].evaluation.valid").value(false));
    }

    @Test
    void savedBuildEndpointUsesTheSameCompatibilityFilter() throws Exception {
        mvc.perform(get("/api/v1/builds/{buildId}/items/{itemId}/alternatives", BUILD_ID, id(1))
                        .with(customer(OWNER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alternatives.length()").value(1))
                .andExpect(jsonPath("$.alternatives[0].productId").value(id(7).toString()))
                .andExpect(jsonPath("$.alternatives[0].evaluation.valid").value(true));
    }

    @Test
    void resultLimitDoesNotHideTheSixthCompatibleCandidate() throws Exception {
        mvc.perform(post("/api/v1/builds/alternatives").contentType(MediaType.APPLICATION_JSON)
                        .content(request(completeLines(), id(3), 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alternatives.length()").value(1))
                .andExpect(jsonPath("$.alternatives[0].productId").value(id(105).toString()));
    }

    @Test
    void anotherCustomerCannotReadSavedBuildAlternatives() throws Exception {
        mvc.perform(get("/api/v1/builds/{buildId}/items/{itemId}/alternatives", BUILD_ID, id(1))
                        .with(customer(id(7001))))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BUILD_NOT_FOUND"));
    }

    @Test
    void savedBuildAlternativesRequireAuthentication() throws Exception {
        mvc.perform(get("/api/v1/builds/{buildId}/items/{itemId}/alternatives", BUILD_ID, id(1)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void staffCannotUseCustomerSavedBuildRoute() throws Exception {
        mvc.perform(get("/api/v1/builds/{buildId}/items/{itemId}/alternatives", BUILD_ID, id(1))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STAFF"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void guestCompositionErrorsKeepTheirExistingHttpCodes() throws Exception {
        mvc.perform(post("/api/v1/builds/alternatives").contentType(MediaType.APPLICATION_JSON)
                        .content(request(List.of(new BuildLine(id(1), 2)), id(1), 5)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUILD_COMPOSITION_INVALID"));
        mvc.perform(post("/api/v1/builds/alternatives").contentType(MediaType.APPLICATION_JSON)
                        .content(request(List.of(new BuildLine(id(1), 1), new BuildLine(id(1), 1)), id(1), 5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUILD_DUPLICATE_PRODUCT"));
    }

    private String request(List<BuildLine> lines, UUID productId, int limit) throws Exception {
        return json.writeValueAsString(Map.of("lines", lines, "productId", productId, "limit", limit));
    }

    private static RequestPostProcessor customer(UUID id) {
        return jwt().jwt(token -> token.subject(id.toString()).claim("roles", List.of("CUSTOMER")))
                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }
}
