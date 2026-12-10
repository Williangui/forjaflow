package br.com.forjaflow.inventory.application.port.outbound;

import br.com.forjaflow.inventory.domain.SecondarySupplyMovement;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.UUID;

public interface SecondarySupplyMovementPort extends CrudRepositoryPort<SecondarySupplyMovement, UUID> {
}
