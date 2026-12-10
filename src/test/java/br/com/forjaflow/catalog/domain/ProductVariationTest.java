package br.com.forjaflow.catalog.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductVariationTest {
    @Test
    void managesSlicingDetailsAndFilamentRecords() {
        Product product = new Product("SKU", "Product");
        product.addVariation("SKU-V1", "Variant");
        ProductVariation variation = product.getVariations().iterator().next();

        variation.updateSlicing("assets/slice.3mf", BigDecimal.TEN, 30, BigDecimal.ONE);
        VariationFilament filament = new VariationFilament(1, Material.PLA, "Black", BigDecimal.TEN);
        variation.setFilaments(Set.of(filament));

        assertThat(variation.getProductId()).isEqualTo(product.getId());
        assertThat(variation.getSlicingFileKey()).isEqualTo("assets/slice.3mf");
        assertThat(variation.getSlicingFilamentGrams()).isEqualByComparingTo("10");
        assertThat(variation.getEstimatedPrintMinutes()).isEqualTo(30);
        assertThat(variation.getPackagingCost()).isEqualByComparingTo("1");
        assertThat(variation.getFilaments()).containsExactly(filament);
    }

    @Test
    void rejectsInvalidSlicingMeasurements() {
        Product product = new Product("SKU", "Product");
        product.addVariation("SKU-V1", "Variant");
        ProductVariation variation = product.getVariations().iterator().next();

        assertThatThrownBy(() -> variation.updateSlicing(null, BigDecimal.ZERO, 1, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.SLICED_FILAMENT_GRAMS_MUST_BE_POSITIVE);
        assertThatThrownBy(() -> variation.updateSlicing(null, BigDecimal.ONE, 0, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.ESTIMATED_PRINT_MINUTES_MUST_BE_POSITIVE);
        assertThatThrownBy(() -> variation.updateSlicing(null, BigDecimal.ONE, 1, BigDecimal.valueOf(-1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.PACKAGING_COST_CANNOT_BE_NEGATIVE);
        assertThatThrownBy(() -> variation.setFilaments(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsBlankVariationIdentifiers() {
        Product product = new Product("SKU", "Product");

        assertThatThrownBy(() -> product.addVariation(" ", "Variant"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> product.addVariation("SKU-V1", " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
