package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class ProductionScrapTest {
    @Test
    void rejectsNonPositiveGramsAndBlankReasons() {
        assertThatThrownBy(() -> new ProductionScrap(null, null, BigDecimal.ZERO, "Support"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.SCRAP_GRAMS_MUST_BE_POSITIVE);
        assertThatThrownBy(() -> new ProductionScrap(null, null, BigDecimal.ONE, " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.SCRAP_REASON_REQUIRED);
    }

    @Test
    void acceptsValidScrapAndTrimsTheReason() {
        new ProductionScrap(mock(ProductionOrder.class), null, BigDecimal.ONE, "  Support material  ");
    }
}
