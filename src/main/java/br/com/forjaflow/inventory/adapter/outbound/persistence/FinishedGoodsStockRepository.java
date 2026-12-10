package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsStockPort;
import br.com.forjaflow.inventory.domain.FinishedGoodsStock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FinishedGoodsStockRepository extends JpaRepository<FinishedGoodsStock, UUID>, FinishedGoodsStockPort {
    Optional<FinishedGoodsStock> findByVariationId(UUID variationId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from FinishedGoodsStock s where s.variation.id = :variationId")
    Optional<FinishedGoodsStock> findByVariationIdForUpdate(@Param("variationId") UUID variationId);
}
