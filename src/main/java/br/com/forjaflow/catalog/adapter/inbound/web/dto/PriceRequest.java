package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record PriceRequest(@NotNull @PositiveOrZero BigDecimal filamentGrams,
                           @NotNull @PositiveOrZero BigDecimal filamentCostPerKg,
                           @NotNull @PositiveOrZero BigDecimal packagingCost,
                           @NotNull @PositiveOrZero BigDecimal otherCost,
                           @NotNull @PositiveOrZero BigDecimal printerPowerWatts,
                           @NotNull @PositiveOrZero BigDecimal printMinutes,
                           @NotNull @PositiveOrZero BigDecimal electricityRatePerKwh,
                           @NotNull @PositiveOrZero BigDecimal machineCostPerHour,
                           @NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal commissionPercent,
                           @NotNull @PositiveOrZero BigDecimal fixedMarketplaceFee,
                           @NotNull @DecimalMin("0.0") @DecimalMax("99.99") BigDecimal targetMarginPercent) {
}
