package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.catalog.domain.Material;
import br.com.forjaflow.shared.domain.Grams;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.Objects;
import lombok.Getter;

@Entity
@Table(name = "filament_spools", uniqueConstraints = @UniqueConstraint(
        name = "uk_filament_spools_code", columnNames = "code"))
@Getter
public class FilamentSpool extends AuditedEntity {
    @Column(nullable = false, length = 80)
    private String code;

    @Column(length = 120)
    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Material material;

    @Column(length = 80)
    private String color;

    @Column(name = "initial_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal initialGrams;

    @Column(name = "remaining_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal remainingGrams;

    @Column(name = "minimum_alert_grams", nullable = false, precision = 12, scale = 3)
    private BigDecimal minimumAlertGrams;

    @Column(name = "purchase_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal purchaseCost;

    @Column(nullable = false, length = 3)
    private String currency = BusinessCodes.BRAZILIAN_REAL;

    protected FilamentSpool() {
    }

    public FilamentSpool(
            String code,
            String brand,
            Material material,
            String color,
            BigDecimal initialGrams,
            BigDecimal minimumAlertGrams,
            BigDecimal purchaseCost
    ) {
        this.code = requireText(code, ValidationFieldLabels.SPOOL_CODE);
        this.brand = brand;
        this.material = Objects.requireNonNull(material, ErrorMessages.MATERIAL_REQUIRED);
        this.color = color;
        this.initialGrams = requireNonNegative(initialGrams, ValidationFieldLabels.INITIAL_GRAMS);
        this.remainingGrams = this.initialGrams;
        this.minimumAlertGrams = requireNonNegative(minimumAlertGrams, ValidationFieldLabels.MINIMUM_ALERT_GRAMS);
        this.purchaseCost = requireNonNegative(purchaseCost, ValidationFieldLabels.PURCHASE_COST);
    }

    public void addStock(Grams grams) {
        BigDecimal value = remainingGrams.add(requireGrams(grams).value());
        if (value.compareTo(initialGrams) > 0) {
            throw new IllegalArgumentException(ErrorMessages.STOCK_CANNOT_EXCEED_INITIAL_GRAMS);
        }
        remainingGrams = value;
    }

    public void removeStock(Grams grams) {
        remainingGrams = new Grams(remainingGrams).subtract(requireGrams(grams)).value();
    }

    public void setStock(Grams grams) {
        BigDecimal value = requireGrams(grams).value();
        if (value.compareTo(initialGrams) > 0) {
            throw new IllegalArgumentException(ErrorMessages.STOCK_CANNOT_EXCEED_INITIAL_GRAMS);
        }
        remainingGrams = value;
    }

    public BigDecimal correctDetails(
            String code,
            String brand,
            Material material,
            String color,
            BigDecimal correctedInitialGrams,
            BigDecimal minimumAlertGrams,
            BigDecimal purchaseCost
    ) {
        BigDecimal updatedInitialGrams = requireNonNegative(correctedInitialGrams, ValidationFieldLabels.INITIAL_GRAMS);
        BigDecimal correctedRemainingGrams = remainingGrams.add(updatedInitialGrams.subtract(initialGrams));
        if (correctedRemainingGrams.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(ErrorMessages.INITIAL_GRAMS_BELOW_CONSUMED_AMOUNT);
        }

        this.code = requireText(code, ValidationFieldLabels.SPOOL_CODE);
        this.brand = brand;
        this.material = Objects.requireNonNull(material, ErrorMessages.MATERIAL_REQUIRED);
        this.color = color;
        this.minimumAlertGrams = requireNonNegative(minimumAlertGrams, ValidationFieldLabels.MINIMUM_ALERT_GRAMS);
        this.purchaseCost = requireNonNegative(purchaseCost, ValidationFieldLabels.PURCHASE_COST);
        BigDecimal initialGramsDifference = updatedInitialGrams.subtract(initialGrams);
        this.initialGrams = updatedInitialGrams;
        this.remainingGrams = correctedRemainingGrams;
        return initialGramsDifference;
    }

    public boolean requiresAlert() {
        return new Grams(remainingGrams).isBelow(new Grams(minimumAlertGrams));
    }

    private static Grams requireGrams(Grams grams) {
        return Objects.requireNonNull(grams, ErrorMessages.GRAMS_REQUIRED);
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        Objects.requireNonNull(value, ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, field));
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_CANNOT_BE_NEGATIVE, field));
        }
        return value;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, field));
        }
        return value.trim();
    }
}
