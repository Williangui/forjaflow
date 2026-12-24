package br.com.forjaflow.catalog.adapter.inbound.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:personalized-pricing;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "forjaflow.files.path=target/test-personalized-pricing",
        "forjaflow.security.admin-user=admin",
        "forjaflow.security.admin-password=test-password",
        "forjaflow.security.jwt-secret=Zm9yamFmbG93LXRlc3Qta2V5LWF0LWxlYXN0LTMyaXRlbXMtc3VwZXItc2FmZQ=="
})
class PersonalizedPricingApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void simulatesSavesAndRetrievesThePersonalizedPricingInTheCatalog() throws Exception {
        String request = request("Placa personalizada");
        mockMvc.perform(post("/api/v1/pricing/personalizados/simulate")
                        .with(user("operator"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").doesNotExist())
                .andExpect(jsonPath("$.suppliesCost").value(12))
                .andExpect(jsonPath("$.baseCost").value(17))
                .andExpect(jsonPath("$.suggestedPrice").value(25.71));

        MvcResult saved = mockMvc.perform(post("/api/v1/pricing/personalizados")
                        .with(user("operator"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("PLACA-000001"))
                .andReturn();
        var savedBody = new ObjectMapper().readTree(saved.getResponse().getContentAsString());
        String productId = savedBody.get("productId").asText();

        mockMvc.perform(get("/api/v1/pricing/personalizados/{productId}", productId)
                        .with(user("operator")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Placa personalizada"))
                .andExpect(jsonPath("$.sku").value("PLACA-000001"))
                .andExpect(jsonPath("$.supplies").isArray())
                .andExpect(jsonPath("$.supplies.length()").value(2));
    }

    @Test
    void allocatesDistinctSkusForConcurrentCreations() throws Exception {
        var executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<String>> requests = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                String body = request("Concurrent item " + i);
                requests.add(() -> {
                    MvcResult response = mockMvc.perform(post("/api/v1/pricing/personalizados")
                                    .with(user("operator"))
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body))
                            .andReturn();
                    if (response.getResponse().getStatus() != 201) {
                        throw new AssertionError(response.getResponse().getContentAsString());
                    }
                    return new ObjectMapper().readTree(response.getResponse().getContentAsString()).get("sku").asText();
                });
            }
            var skus = executor.invokeAll(requests).stream().map(future -> {
                try {
                    return future.get();
                } catch (Exception exception) {
                    throw new RuntimeException(exception);
                }
            }).toList();

            assertThat(skus).hasSize(8).doesNotHaveDuplicates()
                    .allMatch(sku -> sku.matches("CONCURRENT-\\d{6,}"));
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void usesRegisteredSupplyCostAndGeneratesItsSkuAutomatically() throws Exception {
        MvcResult createdSupply = mockMvc.perform(post("/api/v1/inventory/supplies")
                        .with(user("operator"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"MDF Premium","unit":"un","minimumQuantity":0,"unitCost":7.25}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("MDF-000001"))
                .andReturn();
        String supplyId = new ObjectMapper().readTree(createdSupply.getResponse().getContentAsString())
                .get("id").asText();

        mockMvc.perform(post("/api/v1/pricing/personalizados/simulate")
                        .with(user("operator"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Produto com insumo",
                                  "supplies":[{"inventorySupplyId":"%s","quantity":2,"unitCost":0}],
                                  "packagingCost":0,
                                  "otherCost":0,
                                  "commissionPercent":0,
                                  "fixedMarketplaceFee":0,
                                  "targetMarginPercent":30
                                }
                                """.formatted(supplyId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suppliesCost").value(14.5))
                .andExpect(jsonPath("$.supplies[0].unitCost").value(7.25));
    }

    private static String request(String name) {
        return """
                {
                  "name":"%s",
                  "supplies":[
                    {"name":"MDF","quantity":2,"unitCost":4},
                    {"name":"Vinil","quantity":1,"unitCost":4}
                  ],
                  "packagingCost":3,
                  "otherCost":2,
                  "commissionPercent":10,
                  "fixedMarketplaceFee":1,
                  "targetMarginPercent":20
                }
                """.formatted(name);
    }
}
