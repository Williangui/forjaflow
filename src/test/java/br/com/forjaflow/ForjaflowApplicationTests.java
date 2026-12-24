package br.com.forjaflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@org.springframework.test.context.TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:forjaflow;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.flyway.enabled=true",
        "forjaflow.files.path=target/test-file-assets",
        "spring.jpa.hibernate.ddl-auto=validate",
        "forjaflow.security.admin-user=admin",
        "forjaflow.security.admin-password=test-password",
        "forjaflow.security.jwt-secret=Zm9yamFmbG93LXRlc3Qta2V5LWF0LWxlYXN0LTMyaXRlbXMtc3VwZXItc2FmZQ==",
})
class ForjaflowApplicationTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void apiRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsStructuredClientErrorsForMissingResourcesAndInvalidPricing() throws Exception {
        mockMvc.perform(get("/api/v1/products/{id}", java.util.UUID.randomUUID()).with(user("admin")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mockMvc.perform(post("/api/v1/pricing/calculate")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "filamentGrams":100,
                                  "filamentCostPerKg":100,
                                  "packagingCost":5,
                                  "otherCost":0,
                                  "printerPowerWatts":0,
                                  "printMinutes":0,
                                  "electricityRatePerKwh":0,
                                  "machineCostPerHour":0,
                                  "commissionPercent":80,
                                  "fixedMarketplaceFee":2,
                                  "targetMarginPercent":20
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(
                        "Commission and target margin must total less than 100%"));
    }

    @Test
    void savesAndRestoresPricingDefaults() throws Exception {
        mockMvc.perform(get("/api/v1/pricing/settings").with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.packagingCost").value(5));

        mockMvc.perform(put("/api/v1/pricing/settings")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "packagingCost":7.5,
                                  "otherCost":1.25,
                                  "electricityRatePerKwh":0.92,
                                  "machineCostPerHour":2.5,
                                  "commissionPercent":12.5,
                                  "fixedMarketplaceFee":3,
                                  "targetMarginPercent":25
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.packagingCost").value(7.5))
                .andExpect(jsonPath("$.electricityRatePerKwh").value(0.92));

        mockMvc.perform(get("/api/v1/pricing/settings").with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.otherCost").value(1.25))
                .andExpect(jsonPath("$.commissionPercent").value(12.5))
                .andExpect(jsonPath("$.targetMarginPercent").value(25));
    }

    @Test
    void issuesJwtForValidCredentials() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"admin","password":"test-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.displayName").value("admin"))
                .andReturn();
        String token = new ObjectMapper().readTree(login.getResponse().getContentAsString())
                .get("accessToken").asText();
        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/products").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registersCatalogSpoolAndStockMovements() throws Exception {
        MvcResult productResult = mockMvc.perform(post("/api/v1/products")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"PRODUCT-TEST-1","name":"Vaso"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        JsonNode product = new ObjectMapper().readTree(productResult.getResponse().getContentAsString());
        String productId = product.get("id").asText();

        mockMvc.perform(post("/api/v1/products/{id}/variations", productId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"PRODUCT-TEST-1-RED","name":"Vaso vermelho"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.variations.length()").value(1));

        MvcResult spoolResult = mockMvc.perform(post("/api/v1/inventory/spools")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "brand":"Forja",
                                  "material":"PLA",
                                  "color":"Preto",
                                  "initialGrams":1000,
                                  "minimumAlertGrams":100,
                                  "purchaseCost":50.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("BOBINA-000001"))
                .andExpect(jsonPath("$.remainingGrams").value(1000))
                .andReturn();
        String spoolId = new ObjectMapper()
                .readTree(spoolResult.getResponse().getContentAsString())
                .get("id").asText();

        String today = java.time.LocalDate.now(java.time.ZoneOffset.UTC).toString();
        mockMvc.perform(get("/api/v1/finance/entries")
                        .param("from", today).param("to", today)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.description == 'Filament purchase - BOBINA-000001')].amount")
                        .value(org.hamcrest.Matchers.contains(50.0)));

        mockMvc.perform(post("/api/v1/inventory/spools/{spoolId}/movements", spoolId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"CONSUMPTION","grams":950,"note":"Impressao de teste"}
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/inventory/spools/{spoolId}", spoolId)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingGrams").value(50))
                .andExpect(jsonPath("$.alertRequired").value(true));

        mockMvc.perform(post("/api/v1/inventory/spools/{spoolId}/movements", spoolId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"CONSUMPTION","grams":100}
                                """))
                .andExpect(status().isBadRequest());

        MvcResult movementResult = mockMvc.perform(get(
                        "/api/v1/inventory/spools/{spoolId}/movements", spoolId)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode movements = new ObjectMapper().readTree(movementResult.getResponse().getContentAsString());
        assertThat(movements).hasSize(2);
    }

    @Test
    void productionWorkflowAdvancesOrderAndFinishedGoodsStock() throws Exception {
        String variationId = createVariation("WORKFLOW-1");
        MvcResult orderResult = mockMvc.perform(post("/api/v1/orders")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "source":"MANUAL",
                                  "items":[{"variationId":"%s","quantity":1,"unitPrice":25.00}]
                                }
                                """.formatted(variationId)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode order = new ObjectMapper().readTree(orderResult.getResponse().getContentAsString());
        String orderId = order.get("id").asText();
        String itemId = order.get("items").get(0).get("id").asText();

        mockMvc.perform(put("/api/v1/orders/{id}/status", orderId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk());

        MvcResult printerResult = mockMvc.perform(post("/api/v1/printers")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Printer workflow test\",\"averagePowerWatts\":120.5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.averagePowerWatts").value(120.5))
                .andReturn();
        String printerId = new ObjectMapper().readTree(printerResult.getResponse().getContentAsString())
                .get("id").asText();
        mockMvc.perform(put("/api/v1/printers/{printerId}", printerId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Printer workflow test","averagePowerWatts":135.5}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averagePowerWatts").value(135.5));
        mockMvc.perform(put("/api/v1/printers/{id}/ams", printerId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"slots":[{"slotNumber":1,"material":"PLA","color":"Preto"}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amsSlots[0].color").value("Preto"));

        MvcResult productionResult = mockMvc.perform(post("/api/v1/production-orders")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "orderNumber":"PROD-WORKFLOW-1",
                                  "variationId":"%s",
                                  "orderItemId":"%s",
                                  "quantity":1,
                                  "plannedPrintMinutes":30
                                }
                                """.formatted(variationId, itemId)))
                .andExpect(status().isCreated())
                .andReturn();
        String productionId = new ObjectMapper().readTree(productionResult.getResponse().getContentAsString())
                .get("id").asText();

        mockMvc.perform(put("/api/v1/production-orders/{id}/printer", productionId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"printerId\":\"%s\"}".formatted(printerId)))
                .andExpect(status().isOk());
        changeProductionStatus(productionId, "PRINTING");
        mockMvc.perform(post("/api/v1/production-orders/{id}/print-time", productionId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"minutes\":35}"))
                .andExpect(status().isNoContent());
        changeProductionStatus(productionId, "POST_PROCESSING");
        changeProductionStatus(productionId, "PACKING");
        changeProductionStatus(productionId, "READY_FOR_PICKUP");

        mockMvc.perform(get("/api/v1/inventory/finished-goods")
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quantity").value(1));
        mockMvc.perform(get("/api/v1/orders")
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("READY_TO_SHIP"));

        changeProductionStatus(productionId, "SHIPPED");
        mockMvc.perform(get("/api/v1/inventory/finished-goods")
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].quantity").value(0));
    }

    @Test
    void calculatesMarketplacePriceAndDeduplicatesWebhookEvents() throws Exception {
        mockMvc.perform(post("/api/v1/pricing/calculate")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "filamentGrams":100,
                                  "filamentCostPerKg":100,
                                  "packagingCost":5,
                                  "otherCost":0,
                                  "printerPowerWatts":0,
                                  "printMinutes":0,
                                  "electricityRatePerKwh":0,
                                  "machineCostPerHour":0,
                                  "commissionPercent":10,
                                  "fixedMarketplaceFee":2,
                                  "targetMarginPercent":20
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.energyCost").value(0))
                .andExpect(jsonPath("$.suggestedPrice").value(24.29));

        MvcResult channelResult = mockMvc.perform(post("/api/v1/channels")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"TEST\",\"displayName\":\"Test channel\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String channelId = new ObjectMapper().readTree(channelResult.getResponse().getContentAsString())
                .get("id").asText();
        String payload = """
                {"externalEventId":"evt-1","eventType":"ORDER_CREATED","payload":"{\\"id\\":1}"}
                """;
        MvcResult first = mockMvc.perform(post("/api/v1/channels/{id}/webhooks", channelId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andReturn();
        MvcResult duplicate = mockMvc.perform(post("/api/v1/channels/{id}/webhooks", channelId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andReturn();
        assertThat(new ObjectMapper().readTree(first.getResponse().getContentAsString()).get("id").asText())
                .isEqualTo(new ObjectMapper().readTree(duplicate.getResponse().getContentAsString()).get("id").asText());
    }

    @Test
    void calculatesMultipleFilamentsFromRegisteredSpoolCosts() throws Exception {
        MvcResult firstSpool = mockMvc.perform(post("/api/v1/inventory/spools")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brand":"Marca A","material":"PLA","color":"Preto","initialGrams":1000,
                                 "minimumAlertGrams":0,"purchaseCost":20}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        MvcResult secondSpool = mockMvc.perform(post("/api/v1/inventory/spools")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brand":"Marca B","material":"PETG","color":"Branco","initialGrams":500,
                                 "minimumAlertGrams":0,"purchaseCost":15}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String firstSpoolId = new ObjectMapper().readTree(firstSpool.getResponse().getContentAsString())
                .get("id").asText();
        String secondSpoolId = new ObjectMapper().readTree(secondSpool.getResponse().getContentAsString())
                .get("id").asText();

        mockMvc.perform(post("/api/v1/pricing/calculate")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "filaments":[
                                    {"spoolId":"%s","grams":100},
                                    {"spoolId":"%s","grams":200}
                                  ],
                                  "packagingCost":0,
                                  "otherCost":0,
                                  "printerPowerWatts":0,
                                  "printMinutes":0,
                                  "electricityRatePerKwh":0,
                                  "machineCostPerHour":0,
                                  "commissionPercent":0,
                                  "fixedMarketplaceFee":0,
                                  "targetMarginPercent":0
                                }
                                """.formatted(firstSpoolId, secondSpoolId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filamentCost").value(8))
                .andExpect(jsonPath("$.suggestedPrice").value(8));
    }

    @Test
    void storesSlicingSpecificationAndProducesSimplifiedProfitLoss() throws Exception {
        String variationId = createVariation("SLICING-1");
        mockMvc.perform(put("/api/v1/products/variations/{variationId}/slicing", variationId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "slicingFileKey":"slicing/test.3mf",
                                  "filamentGrams":42.5,
                                  "estimatedPrintMinutes":75,
                                  "packagingCost":3.50,
                                  "filaments":[{"slotNumber":1,"material":"PLA","color":"Preto","grams":42.5}]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedPrintMinutes").value(75))
                .andExpect(jsonPath("$.filaments[0].material").value("PLA"));

        String today = java.time.LocalDate.now(java.time.ZoneOffset.UTC).toString();
        mockMvc.perform(post("/api/v1/finance/entries")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"INCOME","category":"SALE","description":"Sale","amount":100,
                                 "currency":"BRL","occurredAt":"%sT12:00:00Z"}
                                """.formatted(today)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/finance/entries")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"EXPENSE","category":"PACKAGING","description":"Package","amount":20,
                                 "currency":"BRL","occurredAt":"%sT13:00:00Z"}
                                """.formatted(today)))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/finance/profit-loss")
                        .param("from", today).param("to", today)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].income").value(100))
                .andExpect(jsonPath("$[0].expenses").value(20))
                .andExpect(jsonPath("$[0].net").value(80));
    }

    @Test
    void registersAndListsMarketplaceSettlements() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        MvcResult channelResult = mockMvc.perform(post("/api/v1/channels")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"SETTLE-%s\",\"displayName\":\"Settlement test\"}".formatted(suffix)))
                .andExpect(status().isCreated())
                .andReturn();
        String channelId = new ObjectMapper().readTree(channelResult.getResponse().getContentAsString())
                .get("id").asText();
        String externalId = "SETTLEMENT-" + suffix;
        mockMvc.perform(post("/api/v1/finance/settlements")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "channelId":"%s",
                                  "externalSettlementId":"%s",
                                  "grossAmount":100,
                                  "feesAmount":10,
                                  "shippingAmount":5,
                                  "refundsAmount":2,
                                  "orderIds":[]
                                }
                                """.formatted(channelId, externalId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.netAmount").value(83));

        MvcResult settlements = mockMvc.perform(get("/api/v1/finance/settlements").with(user("admin")))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(settlements.getResponse().getContentAsString()).contains(externalId);
    }

    @Test
    void storesAndDownloadsPrivateFileAssets() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../project.3mf", "application/octet-stream", "3d-project".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        MvcResult upload = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/api/v1/files")
                        .file(file)
                        .param("type", "SLICING_PROJECT")
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storageKey").isString())
                .andExpect(jsonPath("$.checksumSha256").isString())
                .andReturn();
        String assetId = new ObjectMapper().readTree(upload.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(get("/api/v1/files/{id}", assetId)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().bytes("3d-project".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private String createVariation(String sku) throws Exception {
        MvcResult productResult = mockMvc.perform(post("/api/v1/products")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"%s\",\"name\":\"Workflow product\"}".formatted(sku)))
                .andExpect(status().isCreated())
                .andReturn();
        String productId = new ObjectMapper().readTree(productResult.getResponse().getContentAsString())
                .get("id").asText();
        MvcResult variationResult = mockMvc.perform(post("/api/v1/products/{id}/variations", productId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"%s-VAR\",\"name\":\"Workflow variation\"}".formatted(sku)))
                .andExpect(status().isCreated())
                .andReturn();
        return new ObjectMapper().readTree(variationResult.getResponse().getContentAsString())
                .get("variations").get(0).get("id").asText();
    }

    private void changeProductionStatus(String productionId, String status) throws Exception {
        mockMvc.perform(put("/api/v1/production-orders/{id}/status", productionId)
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"%s\"}".formatted(status)))
                .andExpect(status().isOk());
    }
}
