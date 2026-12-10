package br.com.forjaflow.inventory.application;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.finance.application.FinanceUseCase;
import br.com.forjaflow.finance.domain.FinanceEntryCategory;
import br.com.forjaflow.finance.domain.FinanceEntryType;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@Transactional
@RequiredArgsConstructor
public class SpoolPurchaseUseCase {
    private final InventoryUseCase inventory;
    private final FinanceUseCase finance;

    public FilamentSpool registerPurchase(
            String code,
            String brand,
            Material material,
            String color,
            BigDecimal initialGrams,
            BigDecimal minimumAlertGrams,
            BigDecimal purchaseCost
    ) {
        FilamentSpool spool = inventory.createSpool(
                code, brand, material, color, initialGrams, minimumAlertGrams, purchaseCost);
        if (purchaseCost.signum() > 0) {
            finance.createEntry(
                    FinanceEntryType.EXPENSE,
                    FinanceEntryCategory.FILAMENT,
                    ErrorMessages.format(ErrorMessages.FILAMENT_PURCHASE_EXPENSE_DESCRIPTION, spool.getCode()),
                    purchaseCost,
                    BusinessCodes.BRAZILIAN_REAL,
                    null,
                    Instant.now()
            );
        }
        return spool;
    }
}
