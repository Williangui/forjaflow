package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.SecondarySupplyMovementPort;
import br.com.forjaflow.inventory.domain.SecondarySupplyMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SecondarySupplyMovementRepository extends JpaRepository<SecondarySupplyMovement, UUID>, SecondarySupplyMovementPort {
}
