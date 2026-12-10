package br.com.forjaflow.production.adapter.inbound.web;

import br.com.forjaflow.production.adapter.inbound.web.dto.MaintenanceRequest;
import br.com.forjaflow.production.adapter.inbound.web.dto.ScrapRequest;
import br.com.forjaflow.production.application.ProductionUseCase;
import br.com.forjaflow.production.domain.ProductionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ProductionControllerTest {
    private final ProductionUseCase production = mock(ProductionUseCase.class);
    private final ProductionController controller = new ProductionController(production);

    @Test
    void delegatesPrinterAndProductionQueries() {
        controller.listPrinters();
        controller.listProduction(ProductionStatus.QUEUED);
        verify(production).listPrinters();
        verify(production).listProductionOrders(ProductionStatus.QUEUED);
    }

    @Test
    void delegatesScrapAndMaintenanceOperations() {
        UUID orderId = UUID.randomUUID();
        UUID spoolId = UUID.randomUUID();
        UUID printerId = UUID.randomUUID();
        UUID maintenanceId = UUID.randomUUID();

        controller.recordScrap(orderId, new ScrapRequest(spoolId, BigDecimal.ONE, "Support"));
        controller.createMaintenance(printerId, new MaintenanceRequest("Clean", null, 100L, null));
        controller.listMaintenance(printerId);
        controller.completeMaintenance(maintenanceId);

        verify(production).recordScrap(orderId, spoolId, BigDecimal.ONE, "Support");
        verify(production).createMaintenance(printerId, "Clean", null, 100L, null);
        verify(production).listMaintenance(printerId);
        verify(production).completeMaintenance(maintenanceId);
    }
}
