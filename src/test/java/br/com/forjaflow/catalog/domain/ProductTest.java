package br.com.forjaflow.catalog.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {
    @Test
    void updatesProductAndManagesVariations() {
        Product product = new Product(" PRODUCT-1 ", "  Planter ");

        assertThat(product.getSku()).isEqualTo("PRODUCT-1");
        assertThat(product.getName()).isEqualTo("Planter");
        product.addVariation("PRODUCT-1-RED", "Red");
        assertThat(product.getVariations()).hasSize(1);
        assertThatThrownBy(() -> product.addVariation("product-1-red", "Duplicate"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.DUPLICATE_VARIATION_SKU);

        product.update("PRODUCT-2", "New planter");
        product.deactivate();
        assertThat(product.getSku()).isEqualTo("PRODUCT-2");
        assertThat(product.getName()).isEqualTo("New planter");
        assertThat(product.isActive()).isFalse();
    }

    @Test
    void rejectsMissingSkuAndName() {
        assertThatThrownBy(() -> new Product(" ", "Planter"))
                .isInstanceOf(IllegalArgumentException.class);
        Product product = new Product("SKU", "Product");
        assertThatThrownBy(() -> product.update("SKU", null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
