package br.com.forjaflow.marketplace.application;

import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.marketplace.application.dto.OrderLine;
import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderPort;
import br.com.forjaflow.marketplace.application.port.outbound.SalesChannelPort;
import br.com.forjaflow.marketplace.application.port.outbound.WebhookEventPort;
import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderSource;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import br.com.forjaflow.marketplace.domain.SalesChannel;
import br.com.forjaflow.marketplace.domain.WebhookEvent;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderPort;
import br.com.forjaflow.production.domain.ProductionOrder;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MarketplaceUseCaseTest {
    private final SalesChannelPort channels = mock(SalesChannelPort.class);
    private final MarketplaceOrderPort orders = mock(MarketplaceOrderPort.class);
    private final ProductVariationPort variations = mock(ProductVariationPort.class);
    private final WebhookEventPort webhooks = mock(WebhookEventPort.class);
    private final ProductionOrderPort productionOrders = mock(ProductionOrderPort.class);
    private final MarketplaceUseCase useCase = new MarketplaceUseCase(channels, orders, variations, webhooks,
            productionOrders);

    @BeforeEach
    void setUp() {
        when(channels.save(any(SalesChannel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orders.save(any(MarketplaceOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(webhooks.save(any(WebhookEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productionOrders.save(any(ProductionOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsAndListsChannelsAndOrders() {
        SalesChannel channel = new SalesChannel("SHOP", "Online shop", BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO);
        UUID variationId = UUID.randomUUID();
        ProductVariation variation = mock(ProductVariation.class);
        when(variations.findById(variationId)).thenReturn(Optional.of(variation));
        when(channels.findAll()).thenReturn(List.of(channel));
        when(channels.findById(any())).thenReturn(Optional.of(channel));
        when(orders.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());
        when(orders.findByStatusOrderByShippingDeadlineAsc(MarketplaceOrderStatus.RECEIVED))
                .thenReturn(List.of());

        assertThat(useCase.createChannel("SHOP", "Online shop", null, null, null).name()).isEqualTo("SHOP");
        assertThat(useCase.listChannels()).hasSize(1);
        assertThat(useCase.createOrder(null, "external", MarketplaceOrderSource.MERCADO_LIVRE,
                "Customer", null, null, null, null, null,
                List.of(new OrderLine(variationId, 2, BigDecimal.TEN))).grossAmount())
                .isEqualByComparingTo("20");
        assertThat(useCase.listOrders(null)).isEmpty();
        assertThat(useCase.listOrders(MarketplaceOrderStatus.RECEIVED)).isEmpty();

        UUID orderId = UUID.randomUUID();
        MarketplaceOrder order = new MarketplaceOrder(null, "external-2", MarketplaceOrderSource.CSV,
                null, null, null, null);
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        assertThat(useCase.changeOrderStatus(orderId, MarketplaceOrderStatus.APPROVED).status())
                .isEqualTo(MarketplaceOrderStatus.APPROVED);
    }

    @Test
    void handlesDuplicateAndNewWebhooksAndMissingRecords() {
        UUID channelId = UUID.randomUUID();
        SalesChannel channel = new SalesChannel("SHOP", "Online shop", BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO);
        when(channels.findById(channelId)).thenReturn(Optional.of(channel));
        when(webhooks.findByChannelIdAndExternalEventId(channelId, "event-1"))
                .thenReturn(Optional.empty());

        assertThat(useCase.receiveWebhook(channelId, "event-1", "order.created", "{}").status())
                .isEqualTo(br.com.forjaflow.marketplace.domain.WebhookEventStatus.RECEIVED);
        WebhookEvent existing = new WebhookEvent(channel, "event-1", "order.created", "{}");
        when(webhooks.findByChannelIdAndExternalEventId(channelId, "event-1"))
                .thenReturn(Optional.of(existing));
        assertThat(useCase.receiveWebhook(channelId, "event-1", "order.created", "{}").status())
                .isEqualTo(br.com.forjaflow.marketplace.domain.WebhookEventStatus.RECEIVED);

        when(channels.findById(channelId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.receiveWebhook(channelId, "event-2", "order.created", "{}"))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.createOrder(channelId, "external",
                MarketplaceOrderSource.MERCADO_LIVRE, null, null, null, null,
                BigDecimal.ZERO, BigDecimal.ZERO, List.of()))
                .isInstanceOf(EntityNotFoundException.class);
        UUID variationId = UUID.randomUUID();
        when(channels.findById(channelId)).thenReturn(Optional.of(channel));
        when(variations.findById(variationId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.createOrder(channelId, "external",
                MarketplaceOrderSource.MERCADO_LIVRE, null, null, null, null,
                BigDecimal.ZERO, BigDecimal.ZERO, List.of(new OrderLine(variationId, 1, BigDecimal.ONE))))
                .isInstanceOf(EntityNotFoundException.class);
        UUID orderId = UUID.randomUUID();
        assertThatThrownBy(() -> useCase.changeOrderStatus(orderId, MarketplaceOrderStatus.APPROVED))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void approvingOrderCreatesProductionQueueEntries() {
        UUID orderId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID variationId = UUID.randomUUID();
        MarketplaceOrder order = mock(MarketplaceOrder.class);
        MarketplaceOrderItem item = mock(MarketplaceOrderItem.class);
        ProductVariation variation = mock(ProductVariation.class);

        when(order.getId()).thenReturn(orderId);
        when(order.getItems()).thenReturn(List.of(item));
        when(order.getNotes()).thenReturn("notes");
        when(item.getId()).thenReturn(itemId);
        when(item.getVariation()).thenReturn(variation);
        when(item.getQuantity()).thenReturn(2);
        when(variation.getId()).thenReturn(variationId);
        when(variation.getEstimatedPrintMinutes()).thenReturn(30);
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        when(productionOrders.findByOrderItemId(itemId)).thenReturn(Optional.empty());

        useCase.changeOrderStatus(orderId, MarketplaceOrderStatus.APPROVED);

        verify(productionOrders).save(any(ProductionOrder.class));
    }
}
