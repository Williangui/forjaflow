package br.com.forjaflow.inventory.application;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.inventory.application.port.outbound.FilamentSpoolPort;
import br.com.forjaflow.inventory.application.port.outbound.StockMovementPort;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.inventory.domain.StockMovement;
import br.com.forjaflow.inventory.domain.StockMovementType;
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
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

class InventoryUseCaseTest {
    private final FilamentSpoolPort spools = mock(FilamentSpoolPort.class);
    private final StockMovementPort movements = mock(StockMovementPort.class);
    private final InventoryUseCase useCase = new InventoryUseCase(spools, movements);

    @BeforeEach
    void setUp() {
        reset(spools, movements);
        when(spools.nextSpoolCodeSequenceValue()).thenReturn(1L, 2L, 3L, 4L, 5L);
        when(spools.save(any(FilamentSpool.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(movements.save(any(StockMovement.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsListsAndFindsSpoolsAndMovements() {
        FilamentSpool spool = useCase.createSpool("Forja", Material.PLA, "Black",
                BigDecimal.valueOf(1000), BigDecimal.valueOf(100), BigDecimal.valueOf(50));
        assertThat(spool.getCode()).isEqualTo("BOBINA-000001");
        assertThat(spool.getRemainingGrams()).isEqualByComparingTo("1000");

        when(spools.findAllByOrderByCodeAsc()).thenReturn(List.of(spool));
        when(spools.findById(spool.getId())).thenReturn(Optional.of(spool));
        when(movements.findMovementsForSpool(spool.getId())).thenReturn(List.of());

        assertThat(useCase.listSpools()).containsExactly(spool);
        assertThat(useCase.getSpool(spool.getId())).isSameAs(spool);
        assertThat(useCase.listMovements(spool.getId())).isEmpty();
    }

    @Test
    void generatesSequentialCodesForSpools() {
        FilamentSpool first = useCase.createSpool("Forja", Material.PLA, "Black",
                BigDecimal.valueOf(1000), BigDecimal.valueOf(100), BigDecimal.ZERO);
        FilamentSpool second = useCase.createSpool("Forja", Material.PETG, "White",
                BigDecimal.valueOf(1000), BigDecimal.valueOf(100), BigDecimal.ZERO);

        assertThat(first.getCode()).isEqualTo("BOBINA-000001");
        assertThat(second.getCode()).isEqualTo("BOBINA-000002");
    }

    @Test
    void skipsCodesAlreadyUsedByExistingSpools() {
        when(spools.existsByCode("BOBINA-000001")).thenReturn(true);

        FilamentSpool spool = useCase.createSpool("Forja", Material.PLA, "Black",
                BigDecimal.valueOf(1000), BigDecimal.valueOf(100), BigDecimal.ZERO);

        assertThat(spool.getCode()).isEqualTo("BOBINA-000002");
    }

    @Test
    void registersPurchaseConsumptionAndAdjustmentMovements() {
        UUID id = UUID.randomUUID();
        FilamentSpool spool = new FilamentSpool("SPOOL-2", null, Material.PLA, null,
                BigDecimal.valueOf(1000), BigDecimal.ZERO, BigDecimal.ZERO);
        spool.removeStock(new br.com.forjaflow.shared.domain.Grams(BigDecimal.valueOf(500)));
        when(spools.findLockedById(id)).thenReturn(Optional.of(spool));

        useCase.registerMovement(id, StockMovementType.PURCHASE, BigDecimal.valueOf(100),
                null, null, null, null);
        useCase.registerMovement(id, StockMovementType.ADJUSTMENT, BigDecimal.valueOf(50),
                "OUT", null, null, null);

        assertThat(spool.getRemainingGrams()).isEqualByComparingTo("550");
    }

    @Test
    void rejectsMissingSpoolsInvalidDirectionsAndInsufficientStock() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> useCase.getSpool(id))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.listMovements(id))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.registerMovement(id, StockMovementType.PURCHASE,
                BigDecimal.ONE, null, null, null, null))
                .isInstanceOf(EntityNotFoundException.class);

        FilamentSpool spool = new FilamentSpool("SPOOL-3", null, Material.PLA, null,
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO);
        when(spools.findLockedById(id)).thenReturn(Optional.of(spool));
        assertThatThrownBy(() -> useCase.registerMovement(id, StockMovementType.ADJUSTMENT,
                BigDecimal.ONE, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.ADJUSTMENT_DIRECTION_INVALID);
        assertThatThrownBy(() -> useCase.registerMovement(id, StockMovementType.PURCHASE,
                BigDecimal.ONE, "IN", null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.INVENTORY_ADJUSTMENT_DIRECTION_ONLY);
        assertThatThrownBy(() -> useCase.registerMovement(id, StockMovementType.CONSUMPTION,
                BigDecimal.valueOf(11), null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.INSUFFICIENT_GRAMS);
    }
}
