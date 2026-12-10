package br.com.forjaflow.marketplace.application;

import br.com.forjaflow.catalog.application.port.outbound.ProductVariationPort;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.marketplace.application.dto.MarketplaceWebhookOrderItem;
import br.com.forjaflow.marketplace.application.dto.MarketplaceWebhookOrderPayload;
import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderPort;
import br.com.forjaflow.marketplace.application.port.outbound.WebhookEventPort;
import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderSource;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import br.com.forjaflow.marketplace.domain.WebhookEvent;
import br.com.forjaflow.production.domain.ProductionOrder;
import br.com.forjaflow.production.application.port.outbound.ProductionOrderPort;
import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MarketplaceWebhookProcessor {
    private final WebhookEventPort events;
    private final MarketplaceOrderPort orders;
    private final ProductVariationPort variations;
    private final ProductionOrderPort productionOrders;
    private final JsonMapper jsonMapper;

    @Transactional
    public void process(UUID eventId) {
        WebhookEvent event = events.findByIdForUpdate(eventId)
                .orElseThrow(() -> new EntityNotFoundException(
                        ErrorMessages.format(ErrorMessages.WEBHOOK_EVENT_NOT_FOUND, eventId)));
        if (!isOrderEvent(event.getEventType())) {
            event.markProcessed();
            return;
        }

        MarketplaceWebhookOrderPayload payload = parsePayload(event.getPayload());
        validatePayload(payload);
        UUID channelId = event.getChannel().getId();
        MarketplaceOrder order = orders.findByChannelIdAndExternalOrderId(channelId, payload.externalOrderId())
                .orElseGet(() -> createOrder(event, payload));

        if (Boolean.TRUE.equals(payload.approved()) && order.getStatus() == MarketplaceOrderStatus.RECEIVED) {
            order.transitionTo(MarketplaceOrderStatus.APPROVED);
        }
        if (order.getStatus() == MarketplaceOrderStatus.APPROVED
                || order.getStatus() == MarketplaceOrderStatus.IN_PRODUCTION) {
            createProductionOrders(order);
        }
        event.markProcessed();
    }

    private MarketplaceOrder createOrder(WebhookEvent event, MarketplaceWebhookOrderPayload payload) {
        MarketplaceOrder order = new MarketplaceOrder(event.getChannel(), payload.externalOrderId(), payload.source(),
                payload.customerName(), payload.customerReference(), payload.shippingDeadline(),
                BusinessCodes.MARKETPLACE_WEBHOOK_ORDER);
        for (MarketplaceWebhookOrderItem item : payload.items()) {
            ProductVariation variation = variations.findById(item.variationId())
                    .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                            ErrorMessages.PRODUCT_VARIATION_NOT_FOUND, item.variationId())));
            order.addItem(variation, item.quantity(), item.unitPrice());
        }
        order.setFees(defaultAmount(payload.marketplaceFee()), defaultAmount(payload.shippingFee()));
        if (Boolean.TRUE.equals(payload.approved())) {
            order.transitionTo(MarketplaceOrderStatus.APPROVED);
        }
        return orders.save(order);
    }

    private void createProductionOrders(MarketplaceOrder order) {
        List<MarketplaceOrderItem> items = order.getItems();
        for (int index = 0; index < items.size(); index++) {
            MarketplaceOrderItem item = items.get(index);
            if (productionOrders.findByOrderItemId(item.getId()).isPresent()) {
                continue;
            }
            ProductVariation variation = item.getVariation();
            String orderNumber = productionOrderNumber(order.getId(), index + 1);
            productionOrders.save(new ProductionOrder(orderNumber, item, variation, item.getQuantity(),
                    order.getShippingDeadline(), variation.getEstimatedPrintMinutes(), order.getNotes()));
        }
    }

    private MarketplaceWebhookOrderPayload parsePayload(String payload) {
        try {
            return jsonMapper.readValue(payload, MarketplaceWebhookOrderPayload.class);
        } catch (JacksonException exception) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ORDER_PAYLOAD_INVALID, exception);
        }
    }

    private static void validatePayload(MarketplaceWebhookOrderPayload payload) {
        if (payload == null) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ORDER_PAYLOAD_INVALID);
        }
        if (payload.externalOrderId() == null || payload.externalOrderId().isBlank()) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ORDER_ID_REQUIRED);
        }
        if (payload.source() != MarketplaceOrderSource.MERCADO_LIVRE
                && payload.source() != MarketplaceOrderSource.SHOPEE) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ORDER_SOURCE_INVALID);
        }
        if (payload.items() == null || payload.items().isEmpty()) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ORDER_ITEMS_REQUIRED);
        }
        for (MarketplaceWebhookOrderItem item : payload.items()) {
            if (item == null || item.variationId() == null || item.quantity() <= 0
                    || item.unitPrice() == null || item.unitPrice().signum() < 0) {
                throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ORDER_PAYLOAD_INVALID);
            }
        }
        if (isNegative(payload.marketplaceFee()) || isNegative(payload.shippingFee())) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ORDER_PAYLOAD_INVALID);
        }
    }

    private static boolean isOrderEvent(String eventType) {
        return BusinessCodes.MARKETPLACE_ORDER_CREATED.equalsIgnoreCase(eventType)
                || BusinessCodes.MARKETPLACE_ORDER_APPROVED.equalsIgnoreCase(eventType);
    }

    private static BigDecimal defaultAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private static boolean isNegative(BigDecimal amount) {
        return amount != null && amount.signum() < 0;
    }

    private static String productionOrderNumber(UUID orderId, int itemNumber) {
        return "WH-" + orderId.toString().replace("-", "").substring(0, 20) + "-" + itemNumber;
    }
}
