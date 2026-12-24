package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.dto.PriceInput;
import br.com.forjaflow.catalog.application.dto.PriceResult;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PricingUseCase {
    public PriceResult calculate(PriceInput input) {
        BigDecimal filamentCost = input.filamentGrams()
                .multiply(input.filamentCostPerKg())
                .divide(BigDecimal.valueOf(1000), 4, RoundingMode.HALF_UP);
        return calculate(input, filamentCost);
    }

    public PriceResult calculate(PriceInput input, BigDecimal filamentCost) {
        BigDecimal energyCost = input.printerPowerWatts()
                .multiply(input.printMinutes())
                .multiply(input.electricityRatePerKwh())
                .divide(BigDecimal.valueOf(60_000), 4, RoundingMode.HALF_UP);
        BigDecimal machineCost = input.machineCostPerHour()
                .multiply(input.printMinutes())
                .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal baseCost = filamentCost.add(energyCost).add(machineCost)
                .add(input.packagingCost()).add(input.otherCost());
        BigDecimal commission = input.commissionPercent().movePointLeft(2);
        BigDecimal margin = input.targetMarginPercent().movePointLeft(2);
        BigDecimal denominator = BigDecimal.ONE.subtract(commission).subtract(margin);
        if (denominator.signum() <= 0) {
            throw new IllegalArgumentException(ErrorMessages.PRICING_PERCENTAGES_TOO_HIGH);
        }
        BigDecimal suggestedPrice = baseCost.add(input.fixedMarketplaceFee())
                .divide(denominator, 2, RoundingMode.HALF_UP);
        BigDecimal commissionValue = suggestedPrice.multiply(commission).setScale(2, RoundingMode.HALF_UP);
        BigDecimal estimatedProfit = suggestedPrice.subtract(baseCost).subtract(input.fixedMarketplaceFee())
                .subtract(commissionValue).setScale(2, RoundingMode.HALF_UP);
        return new PriceResult(filamentCost.setScale(2, RoundingMode.HALF_UP),
                energyCost.setScale(2, RoundingMode.HALF_UP),
                machineCost.setScale(2, RoundingMode.HALF_UP),
                baseCost.setScale(2, RoundingMode.HALF_UP), suggestedPrice, commissionValue, estimatedProfit);
    }

}
