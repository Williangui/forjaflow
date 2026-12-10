package br.com.forjaflow.catalog.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VariationFilamentTest {
    @Test
    void createsFilamentSlot() {
        VariationFilament filament = new VariationFilament(4, Material.PETG, "Blue", BigDecimal.TEN);

        assertThat(filament.getSlotNumber()).isEqualTo((short) 4);
        assertThat(filament.getMaterial()).isEqualTo(Material.PETG);
        assertThat(filament.getGrams()).isEqualByComparingTo("10");
    }

    @Test
    void rejectsInvalidSlotMaterialAndWeight() {
        assertThatThrownBy(() -> new VariationFilament(0, Material.PLA, "Black", BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.FILAMENT_SLOT_OUT_OF_RANGE);
        assertThatThrownBy(() -> new VariationFilament(1, Material.PLA, "Black", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.FILAMENT_GRAMS_MUST_BE_POSITIVE);
        assertThatThrownBy(() -> new VariationFilament(1, null, "Black", BigDecimal.ONE))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(ErrorMessages.MATERIAL_REQUIRED);
    }
}
