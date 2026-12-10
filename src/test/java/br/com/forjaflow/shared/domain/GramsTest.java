package br.com.forjaflow.shared.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GramsTest {
    @Test
    void addsSubtractsAndComparesAmounts() {
        Grams amount = Grams.of("125.5");

        assertThat(amount.add(Grams.of(4.5)).value()).isEqualByComparingTo("130.0");
        assertThat(amount.subtract(Grams.of("25.5")).value()).isEqualByComparingTo("100.0");
        assertThat(amount.isBelow(Grams.of("125.5"))).isTrue();
        assertThat(amount.isBelow(Grams.of("125.4"))).isFalse();
    }

    @Test
    void rejectsNegativeOrMissingAmountsAndInsufficientSubtraction() {
        assertThatThrownBy(() -> new Grams(new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.GRAMS_CANNOT_BE_NEGATIVE);
        assertThatThrownBy(() -> new Grams(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Grams.of(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.GRAMS_CANNOT_BE_NEGATIVE);
        assertThatThrownBy(() -> Grams.of("10").subtract(Grams.of("11")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.INSUFFICIENT_GRAMS);
    }
}
