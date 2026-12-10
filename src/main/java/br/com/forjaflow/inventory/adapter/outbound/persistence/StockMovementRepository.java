package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.StockMovementPort;
import br.com.forjaflow.inventory.domain.StockMovement;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID>, StockMovementPort {
    @Query("select movement from StockMovement movement where movement.spool.id = :spoolId order by movement.createdAt desc")
    List<StockMovement> findMovementsForSpool(@Param("spoolId") UUID spoolId);
}
