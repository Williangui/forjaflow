package br.com.forjaflow.production.domain;

import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductionOrderTest {
    @Test
    void tracksProductionStatusAndPrinterAssignment() {
        ProductVariation variation = mock(ProductVariation.class);
        ProductionOrder order = new ProductionOrder("PO-1", null, variation, 1, null, null, null);
        Printer printer = new Printer("Printer", null, null);

        assertThat(order.getStatus()).isEqualTo(ProductionStatus.AWAITING_SLICING);
        assertThat(order.transitionTo(ProductionStatus.QUEUED, null))
                .isEqualTo(ProductionStatus.AWAITING_SLICING);
        order.assignPrinter(printer);
        order.transitionTo(ProductionStatus.PRINTING, null);
        order.recordActualPrintMinutes(15);

        assertThat(order.getPrinterId()).isEqualTo(printer.getId());
        assertThat(order.getActualPrintMinutes()).isEqualTo(15);
    }

    @Test
    void rejectsInvalidDataAndClosedOrderOperations() {
        ProductVariation variation = mock(ProductVariation.class);
        assertThatThrownBy(() -> new ProductionOrder(" ", null, variation, 1, null, 1, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProductionOrder("PO-2", null, variation, 0, null, 1, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProductionOrder("PO-3", null, variation, 1, null, 0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProductionOrder("PO-4", null, variation, 1, null, 1, null)
                .recordActualPrintMinutes(0)).isInstanceOf(IllegalArgumentException.class);

        MarketplaceOrderItem item = mock(MarketplaceOrderItem.class);
        ProductVariation differentVariation = mock(ProductVariation.class);
        when(variation.getId()).thenReturn(UUID.randomUUID());
        when(differentVariation.getId()).thenReturn(UUID.randomUUID());
        when(item.getVariation()).thenReturn(differentVariation);
        when(item.getQuantity()).thenReturn(1);
        assertThatThrownBy(() -> new ProductionOrder("PO-5", item, variation, 1, null, 1, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.PRODUCTION_ORDER_MATCH_INVALID);

        ProductionOrder order = new ProductionOrder("PO-6", null, variation, 1, null, 1, null);
        assertThatThrownBy(() -> order.transitionTo(ProductionStatus.SHIPPED, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.format(ErrorMessages.PRODUCTION_TRANSITION_INVALID,
                        ProductionStatus.QUEUED, ProductionStatus.SHIPPED));
        order.transitionTo(ProductionStatus.CANCELLED, null);
        assertThatThrownBy(() -> order.transitionTo(ProductionStatus.QUEUED, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> order.assignPrinter(new Printer("Printer 2", null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.PRODUCTION_ORDER_CLOSED);
    }
}
