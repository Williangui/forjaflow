package br.com.forjaflow.finance.domain;

import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.SalesChannel;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class MarketplaceSettlementTest {
    @Test
    void calculatesNetAndReconcilesSettlement() {
        MarketplaceSettlement settlement = new MarketplaceSettlement(
                mock(SalesChannel.class), "settlement-1", BigDecimal.valueOf(100),
                BigDecimal.TEN, BigDecimal.valueOf(5), BigDecimal.ONE, null, null);

        settlement.addOrder(mock(MarketplaceOrder.class));
        settlement.reconcile();

        assertThat(settlement.getNetAmount()).isEqualByComparingTo("84");
        assertThat(settlement.isReconciled()).isTrue();
    }

    @Test
    void rejectsMissingSettlementIdAndNegativeAmounts() {
        assertThatThrownBy(() -> new MarketplaceSettlement(
                mock(SalesChannel.class), " ", BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.SETTLEMENT_ID_REQUIRED);
        assertThatThrownBy(() -> new MarketplaceSettlement(
                mock(SalesChannel.class), "settlement-2", BigDecimal.valueOf(-1), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.SETTLEMENT_AMOUNTS_CANNOT_BE_NEGATIVE);
    }
}
