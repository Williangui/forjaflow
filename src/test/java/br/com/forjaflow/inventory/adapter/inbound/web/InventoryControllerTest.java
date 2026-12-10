package br.com.forjaflow.inventory.adapter.inbound.web;

import br.com.forjaflow.inventory.application.InventoryUseCase;
import br.com.forjaflow.inventory.application.SpoolPurchaseUseCase;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryControllerTest {
    private final InventoryUseCase inventory = mock(InventoryUseCase.class);
    private final SpoolPurchaseUseCase spoolPurchases = mock(SpoolPurchaseUseCase.class);
    private final InventoryController controller = new InventoryController(inventory, spoolPurchases);

    @Test
    void listsSpools() {
        when(inventory.listSpools()).thenReturn(List.of());

        controller.listSpools();

        verify(inventory).listSpools();
    }
}
