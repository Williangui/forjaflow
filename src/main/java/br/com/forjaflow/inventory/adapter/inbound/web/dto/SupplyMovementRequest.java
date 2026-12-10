package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import br.com.forjaflow.inventory.domain.SecondarySupplyMovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record SupplyMovementRequest(@NotNull SecondarySupplyMovementType type,
                                    @NotNull @Positive BigDecimal quantity, String direction, String note) {
}
