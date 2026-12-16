package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecondarySupplyTest {
    @Test
    void createsAndNormalizesCharacteristicCategoriesAndValues() {
        SupplyCharacteristicCategory category = new SupplyCharacteristicCategory(" Cor ");
        SupplyCharacteristicValue value = category.addValue(" Verde ");

        assertThat(category.getName()).isEqualTo("Cor");
        assertThat(category.getValues()).containsExactly(value);
        assertThat(value.getCategory()).isSameAs(category);
        assertThat(value.getValue()).isEqualTo("Verde");
    }

    @Test
    void rejectsMissingCharacteristicCategoryAndValueNames() {
        assertThatThrownBy(() -> new SupplyCharacteristicCategory(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SupplyCharacteristicCategory("  "))
                .isInstanceOf(IllegalArgumentException.class);
        SupplyCharacteristicCategory category = new SupplyCharacteristicCategory("Cor");
        assertThatThrownBy(() -> new SupplyCharacteristicValue(null, "Verde"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> category.addValue(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void normalizesSupplyDetailsAndTracksInboundAndOutboundMovements() {
        SecondarySupply supply = new SecondarySupply(
                "  BOX-1 ", "  Shipping box ", " unit ", BigDecimal.ONE, new BigDecimal("2.50"));

        assertThat(supply.getSku()).isEqualTo("BOX-1");
        assertThat(supply.getName()).isEqualTo("Shipping box");
        assertThat(supply.getUnit()).isEqualTo("unit");
        assertThat(supply.getMinimumQuantity()).isEqualByComparingTo("1");
        assertThat(supply.getUnitCost()).isEqualByComparingTo("2.50");

        supply.move(new BigDecimal("3"), true);
        supply.move(BigDecimal.ONE, false);

        assertThat(supply.getQuantity()).isEqualByComparingTo("2");
    }

    @Test
    void rejectsMissingDetailsNegativeValuesAndInvalidMovements() {
        assertThatThrownBy(() -> new SecondarySupply("", "Box", "unit", BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.SKU_NAME_UNIT_REQUIRED);
        assertThatThrownBy(() -> new SecondarySupply("SKU", "Box", "unit", BigDecimal.valueOf(-1), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SecondarySupply("SKU", "Box", "unit", BigDecimal.ZERO, BigDecimal.valueOf(-1)))
                .isInstanceOf(IllegalArgumentException.class);

        SecondarySupply supply = new SecondarySupply("SKU", "Box", "unit", BigDecimal.ZERO, BigDecimal.ZERO);
        assertThatThrownBy(() -> supply.move(BigDecimal.ZERO, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        assertThatThrownBy(() -> supply.move(null, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        assertThatThrownBy(() -> supply.move(BigDecimal.ONE, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.INSUFFICIENT_SUPPLY_STOCK);
    }
}
