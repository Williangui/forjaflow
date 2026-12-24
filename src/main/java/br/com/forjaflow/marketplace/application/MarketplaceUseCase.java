package br.com.forjaflow.marketplace.application;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.marketplace.domain.*;
import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderPort;
import br.com.forjaflow.marketplace.application.port.outbound.SalesChannelPort;
import br.com.forjaflow.marketplace.application.port.outbound.WebhookEventPort;
import br.com.forjaflow.marketplace.application.dto.ChannelView;
import br.com.forjaflow.marketplace.application.dto.OrderLine;
import br.com.forjaflow.marketplace.application.dto.OrderView;
import br.com.forjaflow.marketplace.application.dto.WebhookView;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderPort;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderEventPort;
import br.com.forjaflow.production.domain.ProductionOrder;
import br.com.forjaflow.production.domain.ProductionOrderEvent;
import br.com.forjaflow.production.domain.ProductionStatus;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class MarketplaceUseCase {
    private final SalesChannelPort channels;
    private final MarketplaceOrderPort orders;
    private final ProductVariationPort variations;
    private final WebhookEventPort webhooks;
    private final ProductionOrderPort productionOrders;
    private final ProductionOrderEventPort productionEvents;

    public ChannelView createChannel(String name, String displayName, BigDecimal commission, BigDecimal fixedFee,
                                     BigDecimal freeShipping) {
        SalesChannel channel = channels.save(new SalesChannel(name, displayName, defaultAmount(commission),
                defaultAmount(fixedFee), defaultAmount(freeShipping)));
        return ChannelView.from(channel);
    }

    @Transactional(readOnly = true)
    public List<ChannelView> listChannels() {
        return channels.findAll().stream().map(ChannelView::from).toList();
    }

    public OrderView createOrder(UUID channelId, String externalId, MarketplaceOrderSource source,
                                 String customerName, String customerReference, Instant deadline, String notes,
                                 BigDecimal marketplaceFee, BigDecimal shippingFee, List<OrderLine> lines) {
        return createOrder(channelId, externalId, source, customerName, null, customerReference, deadline, notes,
                marketplaceFee, shippingFee, lines);
    }

    public OrderView createOrder(UUID channelId, String externalId, MarketplaceOrderSource source,
                                 String customerName, String customerPhone, String customerReference,
                                 Instant deadline, String notes, BigDecimal marketplaceFee,
                                 BigDecimal shippingFee, List<OrderLine> lines) {
        SalesChannel channel = channelId == null ? null : channels.findById(channelId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.SALES_CHANNEL_NOT_FOUND, channelId)));
        MarketplaceOrder order = new MarketplaceOrder(
                channel, externalId, source, customerName, customerPhone, customerReference, deadline, notes);
        for (OrderLine line : lines) {
            var variation = variations.findById(line.variationId())
                    .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                            ErrorMessages.PRODUCT_VARIATION_NOT_FOUND, line.variationId())));
            order.addItem(variation, line.quantity(), line.unitPrice(), line.plannedPrintMinutes());
        }
        order.setFees(defaultAmount(marketplaceFee), defaultAmount(shippingFee));
        return OrderView.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderView> listOrders(MarketplaceOrderStatus status) {
        List<MarketplaceOrder> result = status == null
                ? orders.findAllByOrderByCreatedAtDesc()
                : orders.findByStatusOrderByShippingDeadlineAsc(status);
        return result.stream().map(OrderView::from).toList();
    }

    public OrderView changeOrderStatus(UUID id, MarketplaceOrderStatus next) {
        MarketplaceOrder order = orders.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.MARKETPLACE_ORDER_NOT_FOUND, id)));
        order.transitionTo(next);
        if (next == MarketplaceOrderStatus.APPROVED) {
            createProductionOrders(order);
        } else if (next == MarketplaceOrderStatus.IN_PRODUCTION) {
            queueProductionOrders(order);
        }
        return OrderView.from(order);
    }

    public OrderView updateOrder(UUID id, UUID channelId, String externalId, MarketplaceOrderSource source,
                                 String customerName, String customerReference, Instant deadline, String notes,
                                 BigDecimal marketplaceFee, BigDecimal shippingFee, List<OrderLine> lines) {
        return updateOrder(id, channelId, externalId, source, customerName, null, customerReference,
                deadline, notes, marketplaceFee, shippingFee, lines);
    }

    public OrderView updateOrder(UUID id, UUID channelId, String externalId, MarketplaceOrderSource source,
                                 String customerName, String customerPhone, String customerReference,
                                 Instant deadline, String notes, BigDecimal marketplaceFee,
                                 BigDecimal shippingFee, List<OrderLine> lines) {
        MarketplaceOrder order = orders.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.MARKETPLACE_ORDER_NOT_FOUND, id)));
        order.prepareForEditing();

        for (MarketplaceOrderItem item : order.getItems()) {
            if (item.getId() != null) {
                productionOrders.findByOrderItemId(item.getId())
                        .ifPresent(productionOrders::delete);
            }
        }

        SalesChannel channel = channelId == null ? null : channels.findById(channelId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.SALES_CHANNEL_NOT_FOUND, channelId)));
        order.updateDetails(channel, externalId, source, customerName, customerPhone, customerReference,
                deadline, notes);
        order.clearItems();
        for (OrderLine line : lines) {
            var variation = variations.findById(line.variationId())
                    .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                            ErrorMessages.PRODUCT_VARIATION_NOT_FOUND, line.variationId())));
            order.addItem(variation, line.quantity(), line.unitPrice(), line.plannedPrintMinutes());
        }
        order.setFees(defaultAmount(marketplaceFee), defaultAmount(shippingFee));
        return OrderView.from(orders.save(order));
    }

    private void createProductionOrders(MarketplaceOrder order) {
        List<MarketplaceOrderItem> items = order.getItems();
        for (int index = 0; index < items.size(); index++) {
            MarketplaceOrderItem item = items.get(index);
            if (item.getId() == null || productionOrders.findByOrderItemId(item.getId()).isPresent()) {
                continue;
            }
            var variation = item.getVariation();
            String orderNumber = productionOrderNumber(order.getId(), index + 1);
            productionOrders.save(new ProductionOrder(orderNumber, item, variation, item.getQuantity(),
                    order.getShippingDeadline(), item.getPlannedPrintMinutes() == null
                    ? variation.getEstimatedPrintMinutes() : item.getPlannedPrintMinutes(), order.getNotes()));
        }
    }

    private void queueProductionOrders(MarketplaceOrder order) {
        for (MarketplaceOrderItem item : order.getItems()) {
            if (item.getId() == null) continue;
            productionOrders.findByOrderItemId(item.getId()).ifPresent(productionOrder -> {
                if (productionOrder.getStatus() != ProductionStatus.AWAITING_SLICING) return;
                ProductionStatus previous = productionOrder.transitionTo(ProductionStatus.QUEUED,
                        "Pedido enviado para produção.");
                productionOrders.save(productionOrder);
                productionEvents.save(new ProductionOrderEvent(productionOrder, previous,
                        ProductionStatus.QUEUED, "Pedido enviado para produção."));
            });
        }
    }

    private static String productionOrderNumber(UUID orderId, int itemNumber) {
        String id = orderId == null ? UUID.randomUUID().toString() : orderId.toString();
        return "MAN-" + id.replace("-", "").substring(0, 20) + "-" + itemNumber;
    }

    public WebhookView receiveWebhook(UUID channelId, String eventId, String eventType, String payload) {
        SalesChannel channel = channels.findById(channelId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.SALES_CHANNEL_NOT_FOUND, channelId)));
        return webhooks.findByChannelIdAndExternalEventId(channelId, eventId)
                .map(WebhookView::from)
                .orElseGet(() -> WebhookView.from(webhooks.save(new WebhookEvent(channel, eventId, eventType, payload))));
    }

    public WebhookView retryWebhook(UUID channelId, UUID eventId) {
        WebhookEvent event = webhooks.findById(eventId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.WEBHOOK_EVENT_NOT_FOUND, eventId)));
        if (!event.getChannel().getId().equals(channelId)) {
            throw new EntityNotFoundException(ErrorMessages.format(ErrorMessages.WEBHOOK_EVENT_NOT_FOUND, eventId));
        }
        event.retry();
        return WebhookView.from(webhooks.save(event));
    }

    private static BigDecimal defaultAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

}
