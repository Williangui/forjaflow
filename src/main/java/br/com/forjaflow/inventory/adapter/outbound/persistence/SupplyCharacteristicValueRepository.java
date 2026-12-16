package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.SupplyCharacteristicValuePort;
import br.com.forjaflow.inventory.domain.SupplyCharacteristicValue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SupplyCharacteristicValueRepository
        extends JpaRepository<SupplyCharacteristicValue, UUID>, SupplyCharacteristicValuePort {
    Optional<SupplyCharacteristicValue> findByCategory_IdAndValueIgnoreCase(UUID categoryId, String value);
}


