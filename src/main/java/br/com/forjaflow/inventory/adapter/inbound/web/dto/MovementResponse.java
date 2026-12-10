package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import br.com.forjaflow.inventory.domain.StockMovement;
import br.com.forjaflow.inventory.domain.StockMovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MovementResponse(UUID id, UUID spoolId, StockMovementType type, BigDecimal grams,
                               String direction, String referenceType, UUID referenceId, String note,
                               Instant createdAt) {
    public static MovementResponse from(StockMovement movement) {
        return new MovementResponse(movement.getId(), movement.getSpoolId(), movement.getType(),
                movement.getGrams(), movement.getDirection(), movement.getReferenceType(),
                movement.getReferenceId(), movement.getNote(), movement.getCreatedAt());
    }
}
