package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record PricingSettingsRequest(
        @NotNull @PositiveOrZero BigDecimal packagingCost,
        @NotNull @PositiveOrZero BigDecimal otherCost,
        @NotNull @PositiveOrZero BigDecimal electricityRatePerKwh,
        @NotNull @PositiveOrZero BigDecimal machineCostPerHour,
        @NotNull @PositiveOrZero @DecimalMax("100.0") BigDecimal commissionPercent,
        @NotNull @PositiveOrZero BigDecimal fixedMarketplaceFee,
        @NotNull @PositiveOrZero @DecimalMax("99.99") BigDecimal targetMarginPercent
) {
}
