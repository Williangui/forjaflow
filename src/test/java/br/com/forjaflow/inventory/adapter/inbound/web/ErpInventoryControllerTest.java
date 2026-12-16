package br.com.forjaflow.inventory.adapter.inbound.web;

import br.com.forjaflow.inventory.adapter.inbound.web.dto.FinishedGoodsRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.MinimumStockRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyMovementRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyCharacteristicCategoryRequest;
import br.com.forjaflow.inventory.adapter.inbound.web.dto.SupplyCharacteristicValueRequest;
import br.com.forjaflow.inventory.application.InventoryManagementUseCase;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ErpInventoryControllerTest {
    private final InventoryManagementUseCase inventory = mock(InventoryManagementUseCase.class);
    private final ErpInventoryController controller = new ErpInventoryController(inventory);

    @Test
    void delegatesSupplyOperations() {
        UUID supplyId = UUID.randomUUID();
        SupplyRequest request = new SupplyRequest("BOX", "Box", "unit", BigDecimal.ONE, BigDecimal.TEN, null);
        SupplyMovementRequest movement = new SupplyMovementRequest(null, BigDecimal.ONE, "IN", "Purchase");

        controller.createSupply(request);
        controller.listSupplies();
        controller.moveSupply(supplyId, movement);

        verify(inventory).createSupply("BOX", "Box", "unit", BigDecimal.ONE, BigDecimal.TEN, null);
        verify(inventory).listSupplies();
        verify(inventory).moveSupply(supplyId, null, BigDecimal.ONE, "IN", "Purchase");
    }

    @Test
    void delegatesSupplyCharacteristicOperations() {
        UUID categoryId = UUID.randomUUID();
        controller.createSupplyCharacteristicCategory(new SupplyCharacteristicCategoryRequest("Cor"));
        controller.listSupplyCharacteristicCategories();
        controller.addSupplyCharacteristicValue(categoryId, new SupplyCharacteristicValueRequest("Verde"));

        verify(inventory).createSupplyCharacteristicCategory("Cor");
        verify(inventory).listSupplyCharacteristicCategories();
        verify(inventory).addSupplyCharacteristicValue(categoryId, "Verde");
    }

    @Test
    void delegatesFinishedGoodsOperations() {
        UUID variationId = UUID.randomUUID();

        controller.listFinishedGoods();
        controller.adjustFinishedGoods(new FinishedGoodsRequest(variationId, 3, true, "Restock"));
        controller.setFinishedGoodsMinimum(variationId, new MinimumStockRequest(2));

        verify(inventory).listFinishedGoods();
        verify(inventory).adjustFinishedGoods(variationId, 3, true, "Restock");
        verify(inventory).setFinishedGoodsMinimum(variationId, 2);
    }
}
