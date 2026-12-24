package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record SupplyRequest(@NotBlank @Size(max = 160) String name, @NotBlank @Size(max = 24) String unit,
                            @PositiveOrZero BigDecimal minimumQuantity, @PositiveOrZero BigDecimal unitCost,
                            UUID characteristicValueId) {
}
