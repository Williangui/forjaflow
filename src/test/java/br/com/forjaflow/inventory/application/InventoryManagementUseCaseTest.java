package br.com.forjaflow.inventory.application;

import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.inventory.application.dto.FinishedGoodsView;
import br.com.forjaflow.inventory.application.dto.SupplyView;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsMovementPort;
import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsStockPort;
import br.com.forjaflow.inventory.application.port.outbound.SecondarySupplyMovementPort;
import br.com.forjaflow.inventory.application.port.outbound.SecondarySupplyPort;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovementDirection;
import br.com.forjaflow.inventory.domain.FinishedGoodsStock;
import br.com.forjaflow.inventory.domain.SecondarySupply;
import br.com.forjaflow.inventory.domain.SecondarySupplyMovementType;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryManagementUseCaseTest {
    private final SecondarySupplyPort supplies = mock(SecondarySupplyPort.class);
    private final SecondarySupplyMovementPort supplyMovements = mock(SecondarySupplyMovementPort.class);
    private final FinishedGoodsStockPort finishedGoods = mock(FinishedGoodsStockPort.class);
    private final FinishedGoodsMovementPort finishedMovements = mock(FinishedGoodsMovementPort.class);
    private final ProductVariationPort variations = mock(ProductVariationPort.class);
    private final InventoryManagementUseCase useCase = new InventoryManagementUseCase(
            supplies, supplyMovements, finishedGoods, finishedMovements, variations);

    @BeforeEach
    void resetMocks() {
        org.mockito.Mockito.reset(supplies, supplyMovements, finishedGoods, finishedMovements, variations);
        when(supplies.save(any(SecondarySupply.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(finishedGoods.save(any(FinishedGoodsStock.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(supplyMovements.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(finishedMovements.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsAndListsSupplies() {
        SupplyView created = useCase.createSupply("BOX", "Box", "unit", null, null);
        assertThat(created.quantity()).isEqualByComparingTo("0");
        assertThat(created.minimumQuantity()).isEqualByComparingTo("0");

        SecondarySupply supply = new SecondarySupply("TAPE", "Tape", "unit", BigDecimal.ONE, BigDecimal.TEN);
        when(supplies.findAllByOrderByNameAsc()).thenReturn(List.of(supply));

        assertThat(useCase.listSupplies()).containsExactly(SupplyView.from(supply));
    }

    @Test
    void recordsSupplyPurchasesReturnsConsumptionsAndAdjustments() {
        UUID id = UUID.randomUUID();
        SecondarySupply supply = new SecondarySupply("BOX", "Box", "unit", BigDecimal.ZERO, BigDecimal.ZERO);
        when(supplies.findByIdForUpdate(id)).thenReturn(Optional.of(supply));

        useCase.moveSupply(id, SecondarySupplyMovementType.PURCHASE, BigDecimal.TEN, null, null);
        useCase.moveSupply(id, SecondarySupplyMovementType.CONSUMPTION, BigDecimal.ONE, null, null);
        useCase.moveSupply(id, SecondarySupplyMovementType.LOSS, BigDecimal.ONE, null, null);
        useCase.moveSupply(id, SecondarySupplyMovementType.ADJUSTMENT, BigDecimal.ONE, "OUT", null);

        assertThat(supply.getQuantity()).isEqualByComparingTo("7");
        verify(supplyMovements, org.mockito.Mockito.times(4)).save(any());
    }

    @Test
    void rejectsInvalidSupplyAdjustmentDirectionsAndMissingSupplies() {
        UUID id = UUID.randomUUID();
        when(supplies.findByIdForUpdate(id)).thenReturn(Optional.of(
                new SecondarySupply("BOX", "Box", "unit", BigDecimal.ZERO, BigDecimal.ZERO)));

        assertThatThrownBy(() -> useCase.moveSupply(id, SecondarySupplyMovementType.ADJUSTMENT,
                BigDecimal.ONE, "SIDEWAYS", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.ADJUSTMENT_DIRECTION_INVALID);
        assertThatThrownBy(() -> useCase.moveSupply(id, SecondarySupplyMovementType.PURCHASE,
                BigDecimal.ONE, "IN", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.ADJUSTMENT_DIRECTION_ONLY);
        when(supplies.findByIdForUpdate(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.moveSupply(id, SecondarySupplyMovementType.PURCHASE,
                BigDecimal.ONE, null, null))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void adjustsFinishedGoodsAndSetsMinimumStock() {
        UUID variationId = UUID.randomUUID();
        ProductVariation variation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(variationId);
        when(variations.findById(variationId)).thenReturn(Optional.of(variation));
        when(finishedGoods.findByVariationIdForUpdate(variationId)).thenReturn(Optional.empty());

        FinishedGoodsView added = useCase.adjustFinishedGoods(variationId, 5, true, null);
        assertThat(added.quantity()).isEqualTo(5);
        assertThat(added.variationId()).isEqualTo(variationId);

        FinishedGoodsStock stock = new FinishedGoodsStock(variation, 0);
        stock.add(5);
        when(finishedGoods.findByVariationIdForUpdate(variationId)).thenReturn(Optional.of(stock));
        FinishedGoodsView removed = useCase.adjustFinishedGoods(variationId, 2, false, null);
        assertThat(removed.quantity()).isEqualTo(3);

        assertThat(useCase.setFinishedGoodsMinimum(variationId, 3).minimumQuantity()).isEqualTo(3);
    }

    @Test
    void rejectsInvalidFinishedGoodsChangesAndMissingRecords() {
        UUID variationId = UUID.randomUUID();
        when(variations.findById(variationId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.adjustFinishedGoods(variationId, 1, true, null))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.setFinishedGoodsMinimum(variationId, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.MINIMUM_QUANTITY_CANNOT_BE_NEGATIVE);

        when(finishedGoods.findByVariationIdForUpdate(variationId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.setFinishedGoodsMinimum(variationId, 1))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage(ErrorMessages.FINISHED_GOODS_STOCK_NOT_FOUND);

        ProductVariation variation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(variationId);
        when(variations.findById(variationId)).thenReturn(Optional.of(variation));
        when(finishedGoods.findByVariationIdForUpdate(variationId)).thenReturn(Optional.of(
                new FinishedGoodsStock(variation, 0)));
        assertThatThrownBy(() -> useCase.adjustFinishedGoods(variationId, 0, true, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);

        FinishedGoodsStock emptyStock = new FinishedGoodsStock(variation, 0);
        when(finishedGoods.findByVariationIdForUpdate(variationId)).thenReturn(Optional.of(emptyStock));
        assertThatThrownBy(() -> useCase.adjustFinishedGoods(variationId, 1, false, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.INSUFFICIENT_FINISHED_GOODS);
    }

    @Test
    void listsFinishedGoods() {
        UUID variationId = UUID.randomUUID();
        ProductVariation variation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(variationId);
        FinishedGoodsStock stock = new FinishedGoodsStock(variation, 0);
        when(finishedGoods.findAll()).thenReturn(List.of(stock));

        assertThat(useCase.listFinishedGoods())
                .containsExactly(FinishedGoodsView.from(stock));
    }
}
