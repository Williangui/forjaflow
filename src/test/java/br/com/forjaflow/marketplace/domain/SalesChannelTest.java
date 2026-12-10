package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SalesChannelTest {
    @Test
    void normalizesChannelAndUpdatesFees() {
        SalesChannel channel = new SalesChannel(" shop ", " Online shop",
                BigDecimal.TEN, BigDecimal.ONE, BigDecimal.ZERO);

        assertThat(channel.getName()).isEqualTo("SHOP");
        assertThat(channel.getDisplayName()).isEqualTo("Online shop");
        channel.updateFees(new BigDecimal("12.5"), BigDecimal.valueOf(2), BigDecimal.valueOf(4));
        assertThat(channel.getCommissionPercent()).isEqualByComparingTo("12.5");
        assertThat(channel.getFixedFee()).isEqualByComparingTo("2");
        assertThat(channel.getFreeShippingPercent()).isEqualByComparingTo("4");
    }

    @Test
    void rejectsInvalidLabelsPercentagesAndFees() {
        assertThatThrownBy(() -> new SalesChannel(" ", "Shop", BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SalesChannel("SHOP", " ", BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SalesChannel("SHOP", "Shop", new BigDecimal("101"),
                BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.PERCENTAGE_OUT_OF_RANGE);
        assertThatThrownBy(() -> new SalesChannel("SHOP", "Shop", BigDecimal.ZERO,
                BigDecimal.valueOf(-1), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
