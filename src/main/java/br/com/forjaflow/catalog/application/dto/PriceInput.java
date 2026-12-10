package br.com.forjaflow.catalog.application.dto;

import java.math.BigDecimal;

public record PriceInput(BigDecimal filamentGrams, BigDecimal filamentCostPerKg,
                         BigDecimal packagingCost, BigDecimal otherCost, BigDecimal printerPowerWatts,
                         BigDecimal printMinutes, BigDecimal electricityRatePerKwh, BigDecimal machineCostPerHour,
                         BigDecimal commissionPercent, BigDecimal fixedMarketplaceFee,
                         BigDecimal targetMarginPercent) {
}
