package br.com.forjaflow.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.math.BigDecimal;

@Entity
@Table(name = "pricing_settings")
@Getter
public class PricingSettings {
    @Id
    private Long id;

    @Column(name = "packaging_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal packagingCost;

    @Column(name = "other_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal otherCost;

    @Column(name = "electricity_rate_per_kwh", nullable = false, precision = 14, scale = 4)
    private BigDecimal electricityRatePerKwh;

    @Column(name = "machine_cost_per_hour", nullable = false, precision = 14, scale = 2)
    private BigDecimal machineCostPerHour;

    @Column(name = "commission_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal commissionPercent;

    @Column(name = "fixed_marketplace_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal fixedMarketplaceFee;

    @Column(name = "target_margin_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal targetMarginPercent;

    protected PricingSettings() {
    }

    public void update(
            BigDecimal packagingCost,
            BigDecimal otherCost,
            BigDecimal electricityRatePerKwh,
            BigDecimal machineCostPerHour,
            BigDecimal commissionPercent,
            BigDecimal fixedMarketplaceFee,
            BigDecimal targetMarginPercent
    ) {
        this.packagingCost = packagingCost;
        this.otherCost = otherCost;
        this.electricityRatePerKwh = electricityRatePerKwh;
        this.machineCostPerHour = machineCostPerHour;
        this.commissionPercent = commissionPercent;
        this.fixedMarketplaceFee = fixedMarketplaceFee;
        this.targetMarginPercent = targetMarginPercent;
    }
}
