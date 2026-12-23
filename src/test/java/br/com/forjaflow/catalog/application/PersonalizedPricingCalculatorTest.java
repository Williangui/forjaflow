package br.com.forjaflow.catalog.application;

import br.com.forjaflow.catalog.application.dto.PersonalizedPricingInput;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PersonalizedPricingCalculatorTest {
    private final PersonalizedPricingCalculator calculator = new PersonalizedPricingCalculator();

    @Test
    void sumsMultipleSuppliesAndCalculatesPriceForTargetMarginAfterFees() {
        var result = calculator.calculate(new PersonalizedPricingInput("Caneca personalizada", List.of(
                new PersonalizedPricingInput.SupplyInput("Vinil", new BigDecimal("2"), new BigDecimal("10.50")),
                new PersonalizedPricingInput.SupplyInput("Transfer", new BigDecimal("3"), new BigDecimal("2.00"))),
                new BigDecimal("5.00"), new BigDecimal("3.00"), new BigDecimal("10"),
                new BigDecimal("2.00"), new BigDecimal("20")));

        assertThat(result.supplies()).hasSize(2);
        assertThat(result.suppliesCost()).isEqualByComparingTo("27.00");
        assertThat(result.baseCost()).isEqualByComparingTo("35.00");
        assertThat(result.suggestedPrice()).isEqualByComparingTo("52.86");
        assertThat(result.commissionValue()).isEqualByComparingTo("5.29");
        assertThat(result.estimatedProfit()).isEqualByComparingTo("10.57");
    }

    @Test
    void rejectsCommissionAndMarginThatLeaveNoRoomForCost() {
        var input = new PersonalizedPricingInput("Item", List.of(
                new PersonalizedPricingInput.SupplyInput("Vinyl", BigDecimal.ONE, BigDecimal.ONE)),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("80"), BigDecimal.ZERO, new BigDecimal("20"));

        assertThatThrownBy(() -> calculator.calculate(input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("less than 100 percent");
    }

    @Test
    void rejectsMissingSuppliesAndNegativeCosts() {
        var noSupplies = new PersonalizedPricingInput("Item", List.of(), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        assertThatThrownBy(() -> calculator.calculate(noSupplies))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("At least one supply");

        var negativeCost = new PersonalizedPricingInput("Item", List.of(
                new PersonalizedPricingInput.SupplyInput("Vinyl", BigDecimal.ONE, BigDecimal.ONE)),
                new BigDecimal("-0.01"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        assertThatThrownBy(() -> calculator.calculate(negativeCost))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Packaging cost");
    }
}
