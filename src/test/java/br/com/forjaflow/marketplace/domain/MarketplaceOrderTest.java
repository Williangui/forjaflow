package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class MarketplaceOrderTest {
    @Test
    void calculatesTotalsAndAllowsValidStatusTransitions() {
        MarketplaceOrder order = new MarketplaceOrder(null, "external-1", MarketplaceOrderSource.MERCADO_LIVRE,
                "Customer", null, null, null);
        order.addItem(mock(ProductVariation.class), 2, BigDecimal.TEN);
        order.setFees(BigDecimal.valueOf(3), BigDecimal.ONE);

        assertThat(order.getGrossAmount()).isEqualByComparingTo("20");
        assertThat(order.getNetAmount()).isEqualByComparingTo("16");
        assertThat(order.getItems()).hasSize(1);

        order.transitionTo(MarketplaceOrderStatus.APPROVED);
        order.transitionTo(MarketplaceOrderStatus.IN_PRODUCTION);
        order.transitionTo(MarketplaceOrderStatus.READY_TO_SHIP);
        order.transitionTo(MarketplaceOrderStatus.SHIPPED);
        order.transitionTo(MarketplaceOrderStatus.REFUNDED);
        assertThat(order.getStatus()).isEqualTo(MarketplaceOrderStatus.REFUNDED);

        MarketplaceOrder cancelled = new MarketplaceOrder(
                null, "external-cancelled", MarketplaceOrderSource.MANUAL, null, null, null, null);
        cancelled.transitionTo(MarketplaceOrderStatus.CANCELLED);
        assertThat(cancelled.getStatus()).isEqualTo(MarketplaceOrderStatus.CANCELLED);
        assertThatThrownBy(() -> cancelled.transitionTo(MarketplaceOrderStatus.APPROVED))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInvalidOrderDataFeesAndTransitions() {
        assertThatThrownBy(() -> new MarketplaceOrder(null, null, null, null, null, null, null))
                .isInstanceOf(NullPointerException.class);
        MarketplaceOrder order = new MarketplaceOrder(null, "external-2", MarketplaceOrderSource.MERCADO_LIVRE,
                null, null, null, null);

        assertThatThrownBy(() -> order.addItem(mock(ProductVariation.class), 0, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> order.addItem(mock(ProductVariation.class), 1, BigDecimal.valueOf(-1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> order.setFees(null, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> order.setFees(BigDecimal.ZERO, BigDecimal.valueOf(-1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> order.transitionTo(MarketplaceOrderStatus.SHIPPED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.format(ErrorMessages.ORDER_STATUS_TRANSITION_INVALID,
                        MarketplaceOrderStatus.RECEIVED, MarketplaceOrderStatus.SHIPPED));

        order.setFees(BigDecimal.valueOf(100), BigDecimal.ZERO);
        assertThat(order.getNetAmount()).isEqualByComparingTo("0");
    }
}
