package br.com.forjaflow.production.application.dto;

import br.com.forjaflow.production.domain.ProductionOrder;
import br.com.forjaflow.production.domain.ProductionStatus;

import java.time.Instant;
import java.util.UUID;

public record ProductionView(UUID id, String orderNumber, UUID variationId, UUID printerId, int quantity,
                             ProductionStatus status, Instant dueAt, Integer plannedPrintMinutes,
                             Integer actualPrintMinutes, Instant createdAt) {
    public static ProductionView from(ProductionOrder order) {
        return new ProductionView(order.getId(), order.getOrderNumber(), order.getVariationId(),
                order.getPrinterId(), order.getQuantity(), order.getStatus(), order.getDueAt(),
                order.getPlannedPrintMinutes(), order.getActualPrintMinutes(), order.getCreatedAt());
    }
}
