package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "supply_sku_sequences")
public class SupplySkuSequence extends BaseEntity {
    @Column(name = "next_value", nullable = false)
    private long nextValue;

    protected SupplySkuSequence() {
    }

    public long next() {
        return ++nextValue;
    }
}
