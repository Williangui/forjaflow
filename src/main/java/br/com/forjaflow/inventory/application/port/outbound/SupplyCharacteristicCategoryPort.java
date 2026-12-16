package br.com.forjaflow.inventory.application.port.outbound;

import br.com.forjaflow.inventory.domain.SupplyCharacteristicCategory;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplyCharacteristicCategoryPort extends CrudRepositoryPort<SupplyCharacteristicCategory, UUID> {
    Optional<SupplyCharacteristicCategory> findByNameIgnoreCase(String name);

    List<SupplyCharacteristicCategory> findAllByOrderByNameAsc();
}

