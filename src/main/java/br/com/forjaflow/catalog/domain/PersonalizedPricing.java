package br.com.forjaflow.catalog.domain;

import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "personalized_pricing", uniqueConstraints = @UniqueConstraint(
        name = "uk_personalized_pricing_product", columnNames = "product_id"))
@Getter
public class PersonalizedPricing extends AuditedEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ElementCollection
    @CollectionTable(name = "personalized_pricing_supplies",
            joinColumns = @JoinColumn(name = "pricing_id", nullable = false))
    @OrderColumn(name = "line_number")
    private List<PersonalizedSupply> supplies = new ArrayList<>();

    @Column(name = "packaging_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal packagingCost;

    @Column(name = "other_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal otherCost;

    @Column(name = "commission_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal commissionPercent;

    @Column(name = "fixed_marketplace_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal fixedMarketplaceFee;

    @Column(name = "target_margin_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal targetMarginPercent;

    protected PersonalizedPricing() {
    }

    public PersonalizedPricing(Product product, List<PersonalizedSupply> supplies, BigDecimal packagingCost,
                               BigDecimal otherCost, BigDecimal commissionPercent,
                               BigDecimal fixedMarketplaceFee, BigDecimal targetMarginPercent) {
        if (product == null || product.getSegment() != CatalogSegment.PERSONALIZADOS) {
            throw new IllegalArgumentException("Personalized pricing requires a PERSONALIZADOS product");
        }
        if (supplies == null || supplies.isEmpty()) {
            throw new IllegalArgumentException("At least one supply is required");
        }
        this.product = product;
        this.supplies = new ArrayList<>(supplies);
        this.packagingCost = requireNonNegative(packagingCost, "Packaging cost");
        this.otherCost = requireNonNegative(otherCost, "Other costs");
        this.commissionPercent = requirePercentage(commissionPercent, "Commission");
        this.fixedMarketplaceFee = requireNonNegative(fixedMarketplaceFee, "Fixed fee");
        this.targetMarginPercent = requirePercentage(targetMarginPercent, "Target margin");
    }

    public List<PersonalizedSupply> getSupplies() {
        return List.copyOf(supplies);
    }

    private static BigDecimal requireNonNegative(BigDecimal amount, String label) {
        if (amount == null || amount.signum() < 0) {
            throw new IllegalArgumentException(label + " cannot be negative");
        }
        return amount;
    }

    private static BigDecimal requirePercentage(BigDecimal percent, String label) {
        if (percent == null || percent.signum() < 0 || percent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(label + " must be between 0 and 100 percent");
        }
        return percent;
    }
}
