package br.com.forjaflow.inventory.application;

import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.inventory.application.port.outbound.FilamentSpoolPort;
import br.com.forjaflow.inventory.application.port.outbound.StockMovementPort;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.inventory.domain.StockMovement;
import br.com.forjaflow.inventory.domain.StockMovementType;
import br.com.forjaflow.shared.domain.Grams;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class InventoryUseCase {
    private final FilamentSpoolPort spools;
    private final StockMovementPort movements;

    public FilamentSpool createSpool(
            String brand,
            Material material,
            String color,
            BigDecimal initialGrams,
            BigDecimal minimumAlertGrams,
            BigDecimal purchaseCost
    ) {
        String code;
        do {
            code = String.format(Locale.ROOT, "BOBINA-%06d", spools.nextSpoolCodeSequenceValue());
        } while (spools.existsByCode(code));
        FilamentSpool spool = spools.save(new FilamentSpool(
                code, brand, material, color, initialGrams, minimumAlertGrams, purchaseCost));
        movements.save(new StockMovement(
                spool,
                StockMovementType.PURCHASE,
                initialGrams,
                null,
                BusinessCodes.INITIAL_STOCK,
                spool.getId(),
                BusinessCodes.INITIAL_STOCK_NOTE
        ));
        return spool;
    }

    @Transactional(readOnly = true)
    public List<FilamentSpool> listSpools() {
        return spools.findAllByOrderByCodeAsc();
    }

    @Transactional(readOnly = true)
    public FilamentSpool getSpool(UUID id) {
        return spools.findById(id).orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                ErrorMessages.FILAMENT_SPOOL_NOT_FOUND, id)));
    }

    public FilamentSpool updateSpool(
            UUID id,
            String brand,
            Material material,
            String color,
            BigDecimal initialGrams,
            BigDecimal minimumAlertGrams,
            BigDecimal purchaseCost
    ) {
        FilamentSpool spool = spools.findLockedById(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.FILAMENT_SPOOL_NOT_FOUND, id)));
        BigDecimal initialGramsDifference = spool.correctDetails(
                brand, material, color, initialGrams, minimumAlertGrams, purchaseCost);
        spools.save(spool);

        if (initialGramsDifference.signum() != 0) {
            movements.save(new StockMovement(
                    spool,
                    StockMovementType.ADJUSTMENT,
                    initialGramsDifference.abs(),
                    initialGramsDifference.signum() > 0 ? BusinessCodes.INVENTORY_IN : BusinessCodes.INVENTORY_OUT,
                    BusinessCodes.SPOOL_DATA_CORRECTION,
                    spool.getId(),
                    BusinessCodes.SPOOL_INITIAL_WEIGHT_CORRECTION_NOTE
            ));
        }
        return spool;
    }

    @Transactional(readOnly = true)
    public List<StockMovement> listMovements(UUID spoolId) {
        getSpool(spoolId);
        return movements.findMovementsForSpool(spoolId);
    }

    public StockMovement registerMovement(
            UUID spoolId,
            StockMovementType type,
            BigDecimal grams,
            String adjustmentDirection,
            String referenceType,
            UUID referenceId,
            String note
    ) {
        FilamentSpool spool = spools.findLockedById(spoolId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.FILAMENT_SPOOL_NOT_FOUND, spoolId)));
        Grams quantity = new Grams(grams);
        boolean addsStock = switch (type) {
            case PURCHASE, RETURN -> true;
            case CONSUMPTION, LOSS -> false;
            case ADJUSTMENT -> {
                if (!BusinessCodes.INVENTORY_IN.equals(adjustmentDirection)
                        && !BusinessCodes.INVENTORY_OUT.equals(adjustmentDirection)) {
                    throw new IllegalArgumentException(ErrorMessages.ADJUSTMENT_DIRECTION_INVALID);
                }
                yield BusinessCodes.INVENTORY_IN.equals(adjustmentDirection);
            }
        };
        if (type != StockMovementType.ADJUSTMENT && adjustmentDirection != null) {
            throw new IllegalArgumentException(ErrorMessages.INVENTORY_ADJUSTMENT_DIRECTION_ONLY);
        }

        if (addsStock) {
            spool.addStock(quantity);
        } else {
            spool.removeStock(quantity);
        }
        spools.save(spool);

        return movements.save(new StockMovement(
                spool, type, quantity.value(), adjustmentDirection, referenceType, referenceId, note));
    }
}
