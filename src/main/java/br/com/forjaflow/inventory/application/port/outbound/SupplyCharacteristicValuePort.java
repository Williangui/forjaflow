package br.com.forjaflow.inventory.application.port.outbound;

import br.com.forjaflow.inventory.domain.SupplyCharacteristicValue;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;
import java.util.Optional;
import java.util.UUID;

public interface SupplyCharacteristicValuePort extends CrudRepositoryPort<SupplyCharacteristicValue, UUID> {
    Optional<SupplyCharacteristicValue> findByCategory_IdAndValueIgnoreCase(UUID categoryId, String value);
}


