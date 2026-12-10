package br.com.forjaflow.catalog.adapter.inbound.web.dto;

import java.math.BigDecimal;

public record PriceResponse(BigDecimal filamentCost, BigDecimal energyCost, BigDecimal machineCost,
                            BigDecimal baseCost, BigDecimal suggestedPrice,
                            BigDecimal marketplaceCommission, BigDecimal estimatedProfit) {
}
