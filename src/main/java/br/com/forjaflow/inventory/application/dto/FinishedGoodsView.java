package br.com.forjaflow.inventory.application.dto;

import br.com.forjaflow.inventory.domain.FinishedGoodsStock;

import java.util.UUID;

public record FinishedGoodsView(UUID id, UUID variationId, int quantity, int minimumQuantity, boolean lowStock) {
    public static FinishedGoodsView from(FinishedGoodsStock stock) {
        return new FinishedGoodsView(stock.getId(), stock.getVariationId(), stock.getQuantity(),
                stock.getMinimumQuantity(), stock.isLowStock());
    }
}
