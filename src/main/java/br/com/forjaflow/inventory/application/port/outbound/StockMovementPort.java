package br.com.forjaflow.inventory.application.port.outbound;

import br.com.forjaflow.inventory.domain.StockMovement;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.List;
import java.util.UUID;

public interface StockMovementPort extends CrudRepositoryPort<StockMovement, UUID> {
    List<StockMovement> findMovementsForSpool(UUID spoolId);
}
