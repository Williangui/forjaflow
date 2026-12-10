package br.com.forjaflow.catalog.application.dto;

import br.com.forjaflow.catalog.domain.PricingSettings;

import java.math.BigDecimal;

public record PricingSettingsView(
        BigDecimal packagingCost,
        BigDecimal otherCost,
        BigDecimal electricityRatePerKwh,
        BigDecimal machineCostPerHour,
        BigDecimal commissionPercent,
        BigDecimal fixedMarketplaceFee,
        BigDecimal targetMarginPercent
) {
    public static PricingSettingsView from(PricingSettings settings) {
        return new PricingSettingsView(
                settings.getPackagingCost(),
                settings.getOtherCost(),
                settings.getElectricityRatePerKwh(),
                settings.getMachineCostPerHour(),
                settings.getCommissionPercent(),
                settings.getFixedMarketplaceFee(),
                settings.getTargetMarginPercent()
        );
    }
}
