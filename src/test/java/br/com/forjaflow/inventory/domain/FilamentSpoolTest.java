package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.shared.domain.Grams;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FilamentSpoolTest {
    @Test
    void updatesRemainingStockAndRaisesLowStockAlert() {
        FilamentSpool spool = new FilamentSpool("SPOOL-1", "Forja", Material.PLA, "Preto",
                new BigDecimal("1000"), new BigDecimal("200"), new BigDecimal("80"));

        assertThat(spool.getRemainingGrams()).isEqualByComparingTo("1000");
        assertThat(spool.requiresAlert()).isFalse();
        spool.removeStock(Grams.of("850"));
        assertThat(spool.requiresAlert()).isTrue();
        spool.addStock(Grams.of("100"));
        spool.setStock(Grams.of("300"));
        assertThat(spool.getRemainingGrams()).isEqualByComparingTo("300");
        assertThat(spool.requiresAlert()).isFalse();
    }

    @Test
    void rejectsInvalidMetadataAndStockChanges() {
        assertThatThrownBy(() -> new FilamentSpool(" ", null, Material.PLA, null,
                BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FilamentSpool("S", null, null, null,
                BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(ErrorMessages.MATERIAL_REQUIRED);
        assertThatThrownBy(() -> new FilamentSpool("S", null, Material.PLA, null,
                BigDecimal.valueOf(-1), BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);

        FilamentSpool spool = new FilamentSpool("S", null, Material.PLA, null,
                BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO);
        assertThatThrownBy(() -> spool.addStock(Grams.of(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.STOCK_CANNOT_EXCEED_INITIAL_GRAMS);
        assertThatThrownBy(() -> spool.setStock(Grams.of(11)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.STOCK_CANNOT_EXCEED_INITIAL_GRAMS);
        assertThatThrownBy(() -> spool.removeStock(Grams.of(11)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.INSUFFICIENT_GRAMS);
        assertThatThrownBy(() -> spool.setStock(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(ErrorMessages.GRAMS_REQUIRED);
    }
}
