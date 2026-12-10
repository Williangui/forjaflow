package br.com.forjaflow.inventory.application.port.outbound;

import br.com.forjaflow.inventory.domain.FinishedGoodsStock;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.Optional;
import java.util.UUID;

public interface FinishedGoodsStockPort extends CrudRepositoryPort<FinishedGoodsStock, UUID> {
    Optional<FinishedGoodsStock> findByVariationId(UUID variationId);

    Optional<FinishedGoodsStock> findByVariationIdForUpdate(UUID variationId);
}
