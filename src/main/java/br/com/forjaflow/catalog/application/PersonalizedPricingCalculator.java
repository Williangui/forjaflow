package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.dto.PersonalizedPriceResult;
import br.com.forjaflow.catalog.application.dto.PersonalizedPricingInput;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

@Service
public class PersonalizedPricingCalculator {
    public PersonalizedPriceResult calculate(PersonalizedPricingInput input) {
        Objects.requireNonNull(input, "Pricing input is required");
        if (input.name() == null || input.name().isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }
        if (input.supplies() == null || input.supplies().isEmpty()) {
            throw new IllegalArgumentException("At least one supply is required");
        }
        requireNonNegative(input.packagingCost(), "Packaging cost");
        requireNonNegative(input.otherCost(), "Other costs");
        requireNonNegative(input.fixedMarketplaceFee(), "Fixed fee");
        requirePercent(input.commissionPercent(), "Commission");
        requirePercent(input.targetMarginPercent(), "Target margin");

        List<PersonalizedPriceResult.SupplyCost> supplyCosts = input.supplies().stream()
                .map(supply -> {
                    if (supply == null) {
                        throw new IllegalArgumentException("Supply line cannot be null");
                    }
                    var domain = supply.toDomain();
                    BigDecimal total = domain.getQuantity().multiply(domain.getUnitCost());
                    return new PersonalizedPriceResult.SupplyCost(domain.getName(), domain.getQuantity(),
                            domain.getUnitCost(), money(total));
                })
                .toList();
        BigDecimal suppliesCost = supplyCosts.stream()
                .map(PersonalizedPriceResult.SupplyCost::totalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal baseCost = money(suppliesCost.add(input.packagingCost()).add(input.otherCost()));
        BigDecimal fixedFee = money(input.fixedMarketplaceFee());
        BigDecimal commissionRate = input.commissionPercent().movePointLeft(2);
        BigDecimal marginRate = input.targetMarginPercent().movePointLeft(2);
        BigDecimal denominator = BigDecimal.ONE.subtract(commissionRate).subtract(marginRate);
        if (denominator.signum() <= 0) {
            throw new IllegalArgumentException("Commission and target margin must total less than 100 percent");
        }
        BigDecimal suggestedPrice = money(baseCost.add(fixedFee).divide(denominator, 2, RoundingMode.HALF_UP));
        BigDecimal commissionValue = money(suggestedPrice.multiply(commissionRate));
        BigDecimal estimatedProfit = money(suggestedPrice.subtract(baseCost).subtract(fixedFee)
                .subtract(commissionValue));
        return new PersonalizedPriceResult(null, null, input.name().trim(), supplyCosts, money(suppliesCost),
                money(input.packagingCost()), money(input.otherCost()), baseCost,
                input.commissionPercent(), commissionValue, fixedFee, input.targetMarginPercent(),
                suggestedPrice, estimatedProfit);
    }

    private static void requireNonNegative(BigDecimal value, String label) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(label + " cannot be negative");
        }
    }

    private static void requirePercent(BigDecimal value, String label) {
        if (value == null || value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(label + " must be between 0 and 100 percent");
        }
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
