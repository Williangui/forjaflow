package br.com.forjaflow.inventory.adapter.outbound.persistence;

import br.com.forjaflow.inventory.application.port.outbound.FinishedGoodsMovementPort;
import br.com.forjaflow.inventory.domain.FinishedGoodsMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FinishedGoodsMovementRepository extends JpaRepository<FinishedGoodsMovement, UUID>, FinishedGoodsMovementPort {
}
