package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.inventory.domain.FilamentSpool;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SpoolResponse(UUID id, String code, String brand, Material material, String color,
                            BigDecimal initialGrams, BigDecimal remainingGrams, BigDecimal minimumAlertGrams,
                            BigDecimal purchaseCost, String currency, boolean alertRequired,
                            Instant createdAt, Instant updatedAt) {
    public static SpoolResponse from(FilamentSpool spool) {
        return new SpoolResponse(spool.getId(), spool.getCode(), spool.getBrand(), spool.getMaterial(),
                spool.getColor(), spool.getInitialGrams(), spool.getRemainingGrams(),
                spool.getMinimumAlertGrams(), spool.getPurchaseCost(), spool.getCurrency(),
                spool.requiresAlert(), spool.getCreatedAt(), spool.getUpdatedAt());
    }
}
