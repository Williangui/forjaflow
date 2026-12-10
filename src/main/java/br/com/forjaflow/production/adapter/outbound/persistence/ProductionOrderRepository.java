package br.com.forjaflow.production.adapter.outbound.persistence;

import br.com.forjaflow.production.application.port.outbound.ProductionOrderPort;
import br.com.forjaflow.production.domain.ProductionOrder;
import br.com.forjaflow.production.domain.ProductionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;
import java.util.Collection;
import java.util.Optional;

public interface ProductionOrderRepository extends JpaRepository<ProductionOrder, UUID>, ProductionOrderPort {
    List<ProductionOrder> findByStatusOrderByDueAtAsc(ProductionStatus status);

    @Query("""
            select count(distinct p.orderItem.id) from ProductionOrder p
            where p.orderItem.order.id = :orderId and p.status in :statuses
            """)
    long countOrderItemsInStatuses(@Param("orderId") UUID orderId,
                                   @Param("statuses") Collection<ProductionStatus> statuses);

    @Query("select order from ProductionOrder order where order.orderItem.id = :orderItemId")
    Optional<ProductionOrder> findByOrderItemId(@Param("orderItemId") UUID orderItemId);
}
