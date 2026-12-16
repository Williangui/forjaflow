package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record SupplyRequest(@NotBlank String sku, @NotBlank String name, @NotBlank String unit,
                            @PositiveOrZero BigDecimal minimumQuantity, @PositiveOrZero BigDecimal unitCost,
                            UUID characteristicValueId) {
}
