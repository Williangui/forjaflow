package br.com.forjaflow.catalog.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;

@Entity
@Table(name = "product_variations", uniqueConstraints = @UniqueConstraint(
        name = "uk_product_variations_company_sku", columnNames = {"company_id", "sku"}))
@Getter
public class ProductVariation extends AuditedEntity {
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 80)
    private String sku;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "slicing_file_key", length = 500)
    private String slicingFileKey;

    @Column(name = "slicing_filament_grams", precision = 12, scale = 3)
    private BigDecimal slicingFilamentGrams;

    @Column(name = "estimated_print_minutes")
    private Integer estimatedPrintMinutes;

    @Column(name = "packaging_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal packagingCost = BigDecimal.ZERO;

    @jakarta.persistence.OneToMany(mappedBy = "variation", cascade = jakarta.persistence.CascadeType.ALL,
            orphanRemoval = true)
    private Set<VariationFilament> filaments = new LinkedHashSet<>();

    protected ProductVariation() {
    }

    ProductVariation(Product product, String sku, String name) {
        this.product = product;
        this.sku = requireText(sku, ValidationFieldLabels.VARIATION_SKU);
        this.name = requireText(name, ValidationFieldLabels.VARIATION_NAME);
    }

    public java.util.UUID getProductId() {
        return product.getId();
    }

    public CatalogSegment getSegment() {
        return product.getSegment();
    }

    public Set<VariationFilament> getFilaments() {
        return Set.copyOf(filaments);
    }

    public void updateSlicing(String fileKey, BigDecimal grams, Integer printMinutes, BigDecimal packagingCost) {
        if (grams == null || grams.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(ErrorMessages.SLICED_FILAMENT_GRAMS_MUST_BE_POSITIVE);
        }
        if (printMinutes == null || printMinutes <= 0) {
            throw new IllegalArgumentException(ErrorMessages.ESTIMATED_PRINT_MINUTES_MUST_BE_POSITIVE);
        }
        if (packagingCost == null || packagingCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(ErrorMessages.PACKAGING_COST_CANNOT_BE_NEGATIVE);
        }
        this.slicingFileKey = fileKey;
        this.slicingFilamentGrams = grams;
        this.estimatedPrintMinutes = printMinutes;
        this.packagingCost = packagingCost;
    }

    public void setFilaments(Set<VariationFilament> filamentRecords) {
        filaments.clear();
        for (VariationFilament filament : filamentRecords) {
            filament.attachTo(this);
            filaments.add(filament);
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, field));
        }
        return value.trim();
    }
}
