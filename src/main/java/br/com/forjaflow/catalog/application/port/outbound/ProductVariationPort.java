package br.com.forjaflow.catalog.application.port.outbound;

import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.Optional;
import java.util.UUID;

public interface ProductVariationPort extends CrudRepositoryPort<ProductVariation, UUID> {
    Optional<ProductVariation> findByIdWithFilaments(UUID id);

    boolean existsBySkuIgnoreCase(String sku);
}
