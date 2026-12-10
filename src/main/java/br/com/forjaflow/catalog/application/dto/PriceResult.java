package br.com.forjaflow.catalog.application.dto;

import java.math.BigDecimal;

public record PriceResult(BigDecimal filamentCost, BigDecimal energyCost, BigDecimal machineCost,
                          BigDecimal baseCost, BigDecimal suggestedPrice,
                          BigDecimal marketplaceCommission, BigDecimal estimatedProfit) {
}
