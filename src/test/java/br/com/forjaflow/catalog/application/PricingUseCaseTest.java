package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.dto.PriceInput;
import br.com.forjaflow.catalog.application.dto.PriceResult;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingUseCaseTest {
    private final PricingUseCase pricing = new PricingUseCase();

    @Test
    void calculatesCostPriceCommissionAndEstimatedProfit() {
        PriceResult result = pricing.calculate(new PriceInput(
                new BigDecimal("100"),
                new BigDecimal("50"),
                new BigDecimal("2"),
                new BigDecimal("3"),
                new BigDecimal("100"),
                new BigDecimal("60"),
                new BigDecimal("1"),
                new BigDecimal("2"),
                new BigDecimal("10"),
                new BigDecimal("1"),
                new BigDecimal("20")));

        assertThat(result.filamentCost()).isEqualByComparingTo("5.00");
        assertThat(result.energyCost()).isEqualByComparingTo("0.10");
        assertThat(result.machineCost()).isEqualByComparingTo("2.00");
        assertThat(result.baseCost()).isEqualByComparingTo("12.10");
        assertThat(result.suggestedPrice()).isEqualByComparingTo("18.71");
        assertThat(result.marketplaceCommission()).isEqualByComparingTo("1.87");
        assertThat(result.estimatedProfit()).isEqualByComparingTo("3.74");
    }

    @Test
    void rejectsCommissionAndMarginThatConsumeTheEntirePrice() {
        PriceInput input = new PriceInput(
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("80"), BigDecimal.ZERO, new BigDecimal("20"));

        assertThatThrownBy(() -> pricing.calculate(input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.PRICING_PERCENTAGES_TOO_HIGH);
    }
}
