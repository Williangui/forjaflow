package br.com.forjaflow.production.application.port.outbound;

import br.com.forjaflow.production.domain.ProductionOrder;
import br.com.forjaflow.production.domain.ProductionStatus;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductionOrderPort extends CrudRepositoryPort<ProductionOrder, UUID> {
    List<ProductionOrder> findAllByOrderByCreatedAtDesc();

    List<ProductionOrder> findByStatusOrderByDueAtAsc(ProductionStatus status);

    long countOrderItemsInStatuses(UUID orderId, Collection<ProductionStatus> statuses);

    Optional<ProductionOrder> findByOrderItemId(UUID orderItemId);

    void delete(ProductionOrder productionOrder);
}
