package br.com.forjaflow.marketplace.application.dto;

import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderSource;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderView(UUID id, String externalOrderId, MarketplaceOrderSource source,
                        MarketplaceOrderStatus status, UUID channelId, String customerName, String customerPhone,
                        String customerReference,
                        BigDecimal grossAmount, BigDecimal marketplaceFee, BigDecimal shippingFee,
                        BigDecimal netAmount, Instant shippingDeadline, String notes, Instant createdAt, List<ItemView> items) {
    public static OrderView from(MarketplaceOrder order) {
        return new OrderView(order.getId(), order.getExternalOrderId(), order.getSource(), order.getStatus(),
                order.getChannel() == null ? null : order.getChannel().getId(),
                order.getCustomerName(), order.getCustomerPhone(), order.getCustomerReference(), order.getGrossAmount(),
                order.getMarketplaceFee(), order.getShippingFee(), order.getNetAmount(),
                order.getShippingDeadline(), order.getNotes(), order.getCreatedAt(),
                order.getItems().stream().map(ItemView::from).toList());
    }
}
