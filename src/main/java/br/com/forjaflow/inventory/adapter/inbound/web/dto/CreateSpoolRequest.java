package br.com.forjaflow.inventory.adapter.inbound.web.dto;

import br.com.forjaflow.catalog.domain.Material;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateSpoolRequest(@NotBlank String code, String brand, @NotNull Material material, String color,
                                @NotNull @DecimalMin(value = "0.001") @Digits(integer = 9, fraction = 3)
                                BigDecimal initialGrams,
                                @NotNull @DecimalMin(value = "0.000") @Digits(integer = 9, fraction = 3)
                                BigDecimal minimumAlertGrams,
                                @NotNull @DecimalMin(value = "0.00") @Digits(integer = 12, fraction = 2)
                                BigDecimal purchaseCost) {
}
