package br.com.forjaflow.shared.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {
    private static final Currency BRL = Currency.getInstance("BRL");

    @Test
    void createsAndOperatesWithBrazilianCurrency() {
        Money amount = Money.brl("2.50");

        assertThat(amount.currency()).isEqualTo(BRL);
        assertThat(amount.add(new Money(new BigDecimal("1.25"), BRL)).amount())
                .isEqualByComparingTo("3.75");
        assertThat(amount.multiply(new BigDecimal("2")).amount()).isEqualByComparingTo("5.00");
    }

    @Test
    void rejectsNegativeAmountsAndMissingValues() {
        assertThatThrownBy(() -> new Money(new BigDecimal("-0.01"), BRL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.AMOUNT_CANNOT_BE_NEGATIVE);
        assertThatThrownBy(() -> new Money(null, BRL))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Money(BigDecimal.ONE, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Money(BigDecimal.ONE, BRL).multiply(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsAdditionAcrossCurrencies() {
        Money amount = new Money(BigDecimal.ONE, BRL);
        Money otherCurrency = new Money(BigDecimal.ONE, Currency.getInstance("USD"));

        assertThatThrownBy(() -> amount.add(otherCurrency))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.CURRENCY_MISMATCH);
    }
}
