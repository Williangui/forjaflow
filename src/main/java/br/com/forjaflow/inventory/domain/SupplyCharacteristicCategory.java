package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

@Entity
@Table(name = "supply_characteristic_categories")
@Getter
public class SupplyCharacteristicCategory extends AuditedEntity {
    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @OneToMany(mappedBy = "category", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
    @OrderBy("value ASC")
    private List<SupplyCharacteristicValue> values = new ArrayList<>();

    protected SupplyCharacteristicCategory() {
    }

    public SupplyCharacteristicCategory(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("O nome da categoria é obrigatório.");
        }
        this.name = name.trim();
    }

    public SupplyCharacteristicValue addValue(String value) {
        SupplyCharacteristicValue characteristicValue = new SupplyCharacteristicValue(this, value);
        values.add(characteristicValue);
        return characteristicValue;
    }
}

