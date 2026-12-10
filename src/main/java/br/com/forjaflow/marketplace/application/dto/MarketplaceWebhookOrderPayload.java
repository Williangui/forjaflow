package br.com.forjaflow.marketplace.application.dto;

import br.com.forjaflow.marketplace.domain.MarketplaceOrderSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record MarketplaceWebhookOrderPayload(String externalOrderId, MarketplaceOrderSource source,
                                             String customerName, String customerReference,
                                             Instant shippingDeadline, BigDecimal marketplaceFee,
                                             BigDecimal shippingFee, Boolean approved,
                                             List<MarketplaceWebhookOrderItem> items) {
}
