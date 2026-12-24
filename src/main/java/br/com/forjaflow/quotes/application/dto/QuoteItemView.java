package br.com.forjaflow.quotes.application.dto;

import br.com.forjaflow.quotes.domain.QuoteItem;

import java.math.BigDecimal;
import java.util.UUID;

public record QuoteItemView(UUID id, String description, int quantity, BigDecimal unitPrice,
                            BigDecimal total, UUID variationId, Integer plannedPrintMinutes) {
    public static QuoteItemView from(QuoteItem item) {
        return new QuoteItemView(item.getId(), item.getDescription(), item.getQuantity(),
                item.getUnitPrice(), item.getTotal(), item.getVariationId(), item.getPlannedPrintMinutes());
    }
}
