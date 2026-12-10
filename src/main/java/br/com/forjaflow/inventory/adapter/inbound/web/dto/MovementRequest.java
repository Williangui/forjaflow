package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import br.com.forjaflow.inventory.domain.StockMovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record MovementRequest(@NotNull StockMovementType type,
                              @NotNull @DecimalMin(value = "0.001") @Digits(integer = 9, fraction = 3)
                              BigDecimal grams,
                              String direction, @Size(max = 80) String referenceType, UUID referenceId,
                              @Size(max = 500) String note) {
}
