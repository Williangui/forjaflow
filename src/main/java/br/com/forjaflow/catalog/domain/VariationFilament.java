package br.com.forjaflow.catalog.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;

import java.math.BigDecimal;

@Entity
@Table(name = "variation_filaments", uniqueConstraints = @UniqueConstraint(
        name = "uk_variation_filament_slot", columnNames = {"variation_id", "slot_number"}))
@Getter
public class VariationFilament extends BaseEntity {
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variation_id", nullable = false)
    private ProductVariation variation;

    @Column(name = "slot_number", nullable = false)
    private short slotNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Material material;

    @Column(length = 80)
    private String color;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal grams;

    protected VariationFilament() {
    }

    public VariationFilament(int slotNumber, Material material, String color, BigDecimal grams) {
        if (slotNumber < 1 || slotNumber > 4) {
            throw new IllegalArgumentException(ErrorMessages.FILAMENT_SLOT_OUT_OF_RANGE);
        }
        if (grams == null || grams.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(ErrorMessages.FILAMENT_GRAMS_MUST_BE_POSITIVE);
        }
        this.slotNumber = (short) slotNumber;
        this.material = java.util.Objects.requireNonNull(material, ErrorMessages.MATERIAL_REQUIRED);
        this.color = color;
        this.grams = grams;
    }

    void attachTo(ProductVariation variation) {
        this.variation = variation;
    }

}
