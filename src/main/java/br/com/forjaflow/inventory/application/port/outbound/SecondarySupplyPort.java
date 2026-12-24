package br.com.forjaflow.inventory.application.port.outbound;

import br.com.forjaflow.inventory.domain.SecondarySupply;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface SecondarySupplyPort extends CrudRepositoryPort<SecondarySupply, UUID> {
    boolean existsBySkuIgnoreCase(String sku);

    Optional<SecondarySupply> findByIdForUpdate(UUID id);

    List<SecondarySupply> findAllByOrderByNameAsc();
}
