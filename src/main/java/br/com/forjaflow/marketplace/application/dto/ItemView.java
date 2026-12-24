package br.com.forjaflow.marketplace.application.dto;

import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemView(UUID id, UUID variationId, int quantity, BigDecimal unitPrice, BigDecimal lineTotal,
                       Integer plannedPrintMinutes) {
    public static ItemView from(MarketplaceOrderItem item) {
        return new ItemView(item.getId(), item.getVariation().getId(), item.getQuantity(),
                item.getUnitPrice(), item.getLineTotal(), item.getPlannedPrintMinutes());
    }
}
