package br.com.forjaflow.quotes.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuoteTest {
    @Test
    void calculatesItemTotalsAndCanOnlyConvertOnce() {
        Quote quote = new Quote("0001", "Cliente", null, LocalDate.now().plusDays(7),
                LocalDate.now().plusDays(14), "Minha empresa", null, null, null, null, null);
        quote.addItem("Caneca personalizada", 2, new BigDecimal("19.90"), null);
        quote.addItem("Embalagem", 1, new BigDecimal("4.50"), 35, null);

        assertThat(quote.getTotal()).isEqualByComparingTo("44.30");
        assertThat(quote.getItems()).hasSize(2);
        assertThat(quote.getItems().get(1).getPlannedPrintMinutes()).isEqualTo(35);

        quote.markConverted();

        assertThat(quote.getStatus()).isEqualTo(QuoteStatus.CONVERTED);
        assertThatThrownBy(quote::markConverted)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsInvalidCustomerAndQuoteItems() {
        assertThatThrownBy(() -> new Quote("0001", " ", null, LocalDate.now(),
                LocalDate.now(), "Minha empresa", null, null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);

        Quote quote = new Quote("0001", "Cliente", null, LocalDate.now(),
                LocalDate.now(), "Minha empresa", null, null, null, null, null);
        assertThatThrownBy(() -> quote.addItem(" ", 1, BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> quote.addItem("Produto", 0, BigDecimal.ONE, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> quote.addItem("Produto", 1, new BigDecimal("-0.01"), null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(quote.getItems()).isEmpty();
    }
}
