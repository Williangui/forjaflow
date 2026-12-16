package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.SupplyCharacteristicCategoryPort;
import br.com.forjaflow.inventory.domain.SupplyCharacteristicCategory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplyCharacteristicCategoryRepository
        extends JpaRepository<SupplyCharacteristicCategory, UUID>, SupplyCharacteristicCategoryPort {
    Optional<SupplyCharacteristicCategory> findByNameIgnoreCase(String name);

    @EntityGraph(attributePaths = "values")
    List<SupplyCharacteristicCategory> findAllByOrderByNameAsc();
}


