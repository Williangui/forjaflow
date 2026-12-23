package br.com.forjaflow.catalog.application.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PersonalizedPriceResult(
        UUID productId,
        String sku,
        String name,
        List<SupplyCost> supplies,
        BigDecimal suppliesCost,
        BigDecimal packagingCost,
        BigDecimal otherCost,
        BigDecimal baseCost,
        BigDecimal commissionPercent,
        BigDecimal commissionValue,
        BigDecimal fixedMarketplaceFee,
        BigDecimal targetMarginPercent,
        BigDecimal suggestedPrice,
        BigDecimal estimatedProfit
) {
    public record SupplyCost(String name, BigDecimal quantity, BigDecimal unitCost, BigDecimal totalCost) {
    }
}
