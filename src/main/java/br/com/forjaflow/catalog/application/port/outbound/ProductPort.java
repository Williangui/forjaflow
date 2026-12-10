package br.com.forjaflow.catalog.application.port.outbound;

import br.com.forjaflow.catalog.domain.Product;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductPort extends CrudRepositoryPort<Product, UUID> {
    boolean existsBySkuIgnoreCase(String sku);

    List<Product> findAllWithVariations();

    Optional<Product> findWithVariationsById(UUID id);
}
