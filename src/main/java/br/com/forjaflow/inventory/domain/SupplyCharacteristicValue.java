package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;

@Entity
@Table(name = "supply_characteristic_values", uniqueConstraints =
        @UniqueConstraint(name = "uq_supply_characteristic_value", columnNames = {"category_id", "characteristic_value"}))
@Getter
public class SupplyCharacteristicValue extends AuditedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private SupplyCharacteristicCategory category;

    @Column(name = "characteristic_value", nullable = false, length = 80)
    private String value;

    protected SupplyCharacteristicValue() {
    }

    public SupplyCharacteristicValue(SupplyCharacteristicCategory category, String value) {
        if (category == null) {
            throw new IllegalArgumentException("A categoria da característica é obrigatória.");
        }
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("O valor da característica é obrigatório.");
        }
        this.category = category;
        this.value = value.trim();
    }
}


