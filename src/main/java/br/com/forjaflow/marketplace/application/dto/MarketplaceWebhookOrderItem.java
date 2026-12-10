package br.com.forjaflow.marketplace.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record MarketplaceWebhookOrderItem(UUID variationId, int quantity, BigDecimal unitPrice) {
}
