// End-to-end integration flow from build to cart, checkout and admin fulfillment
package vn.edu.hcmut.smartpc.modules.commerce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import vn.edu.hcmut.smartpc.TestcontainersConfiguration;
import vn.edu.hcmut.smartpc.modules.commerce.adapter.out.CatalogAdapter;
import vn.edu.hcmut.smartpc.modules.commerce.adapter.out.InMemoryCartRepositoryAdapter;
import vn.edu.hcmut.smartpc.modules.commerce.adapter.out.InMemoryOrderRepositoryAdapter;
import vn.edu.hcmut.smartpc.modules.commerce.adapter.out.PcBuilderAdapter;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CatalogPort.ProductSnapshot;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.PcBuilderPort.BuildItemSnapshot;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.PcBuilderPort.BuildSnapshot;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Import(TestcontainersConfiguration.class)
class CheckoutIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CatalogAdapter catalogAdapter;
    @Autowired private PcBuilderAdapter pcBuilderAdapter;
    @Autowired private InMemoryCartRepositoryAdapter cartRepository;
    @Autowired private InMemoryOrderRepositoryAdapter orderRepository;

    private UUID customerId;
    private UUID buildId;

    @BeforeEach
    void setUp() {
        cartRepository.clearAll();
        orderRepository.clearAll();
        catalogAdapter.clearAll();
        pcBuilderAdapter.clearAll();

        customerId = UUID.randomUUID();
        UUID cpuId = UUID.randomUUID();
        buildId = UUID.randomUUID();

        catalogAdapter.putProduct(new ProductSnapshot(cpuId, "CPU-I5", "Intel Core i5", BigDecimal.valueOf(5000000), 5, true));
        pcBuilderAdapter.putBuild(new BuildSnapshot(buildId, customerId, true, true, List.of(new BuildItemSnapshot(cpuId, 1))));
    }

    @Test
    @DisplayName("Should complete cart checkout and prevent duplicate submission via cleared cart")
    void shouldCompleteCheckoutAndPreventDuplicates() throws Exception {
        mockMvc.perform(post("/api/v1/cart/builds")
                .header("X-Customer-Id", customerId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"buildId\":\"" + buildId + "\"}"))
                .andExpect(status().isOk());

        String placeOrderPayload = """
                {
                    "shippingAddress": {
                        "recipientName": "Lam Ho Huu Tin",
                        "phone": "0901234567",
                        "street": "268 Ly Thuong Kiet",
                        "ward": "District 10",
                        "province": "HCMC"
                    },
                    "paymentMethod": "COD",
                    "promotionCode": "WELCOME",
                    "confirmedTotal": 5000000
                }
                """;

        mockMvc.perform(post("/api/v1/orders")
                .header("X-Customer-Id", customerId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(placeOrderPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.total").value(5000000));

        mockMvc.perform(post("/api/v1/orders")
                .header("X-Customer-Id", customerId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content(placeOrderPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STATE_CONFLICT"));
    }
}