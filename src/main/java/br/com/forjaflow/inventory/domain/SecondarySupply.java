package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;

@Entity
@Table(name = "secondary_supplies")
@Getter
public class SecondarySupply extends AuditedEntity {
    @Column(nullable = false, unique = true, length = 80) private String sku;
    @Column(nullable = false, length = 160) private String name;
    @Column(nullable = false, length = 24) private String unit;
    @Column(nullable = false, precision = 12, scale = 3) private BigDecimal quantity = BigDecimal.ZERO;
    @Column(name = "minimum_quantity", nullable = false, precision = 12, scale = 3) private BigDecimal minimumQuantity = BigDecimal.ZERO;
    @Column(name = "unit_cost", nullable = false, precision = 14, scale = 4) private BigDecimal unitCost = BigDecimal.ZERO;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "characteristic_value_id")
    private SupplyCharacteristicValue characteristicValue;
    @Column(nullable = false) private boolean active = true;
    protected SecondarySupply() {
    }

    public SecondarySupply(String sku, String name, String unit, BigDecimal minimumQuantity, BigDecimal unitCost) {
        this(sku, name, unit, minimumQuantity, unitCost, null);
    }

    public SecondarySupply(String sku, String name, String unit, BigDecimal minimumQuantity,
                           BigDecimal unitCost, SupplyCharacteristicValue characteristicValue) {
        if (sku == null || sku.isBlank() || name == null || name.isBlank() || unit == null || unit.isBlank()) {
            throw new IllegalArgumentException(ErrorMessages.SKU_NAME_UNIT_REQUIRED);
        }
        this.sku = sku.trim();
        this.name = name.trim();
        this.unit = unit.trim();
        this.minimumQuantity = nonNegative(minimumQuantity, ValidationFieldLabels.MINIMUM_QUANTITY);
        this.unitCost = nonNegative(unitCost, ValidationFieldLabels.UNIT_COST);
        this.characteristicValue = characteristicValue;
    }

    public void move(BigDecimal amount, boolean inbound) {
        BigDecimal value = positive(amount);
        BigDecimal next = inbound ? quantity.add(value) : quantity.subtract(value);
        if (next.signum() < 0) throw new IllegalArgumentException(ErrorMessages.INSUFFICIENT_SUPPLY_STOCK);
        quantity = next;
    }

    private static BigDecimal positive(BigDecimal value) {
        if (value == null || value.signum() <= 0) throw new IllegalArgumentException(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        return value;
    }

    private static BigDecimal nonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_CANNOT_BE_NEGATIVE, field));
        }
        return value;
    }

}
