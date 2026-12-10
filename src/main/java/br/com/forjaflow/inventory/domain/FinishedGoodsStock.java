package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.UpdatedEntity;
import br.com.forjaflow.catalog.domain.ProductVariation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.AccessLevel;

import java.util.UUID;

@Entity
@Table(name = "finished_goods_stock")
@Getter
public class FinishedGoodsStock extends UpdatedEntity {
    @Getter(AccessLevel.NONE)
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variation_id", nullable = false, unique = true)
    private ProductVariation variation;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "minimum_quantity", nullable = false)
    private int minimumQuantity;
    protected FinishedGoodsStock() {
    }

    public FinishedGoodsStock(ProductVariation variation, int minimumQuantity) {
        if (minimumQuantity < 0) throw new IllegalArgumentException(ErrorMessages.MINIMUM_QUANTITY_CANNOT_BE_NEGATIVE);
        this.variation = variation;
        this.minimumQuantity = minimumQuantity;
    }

    public void add(int amount) {
        if (amount <= 0) throw new IllegalArgumentException(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        quantity = Math.addExact(quantity, amount);
    }

    public void remove(int amount) {
        if (amount <= 0) throw new IllegalArgumentException(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        if (quantity < amount) throw new IllegalArgumentException(ErrorMessages.INSUFFICIENT_FINISHED_GOODS);
        quantity -= amount;
    }

    public void setMinimumQuantity(int minimumQuantity) {
        if (minimumQuantity < 0) throw new IllegalArgumentException(ErrorMessages.MINIMUM_QUANTITY_CANNOT_BE_NEGATIVE);
        this.minimumQuantity = minimumQuantity;
    }

    public UUID getVariationId() { return variation.getId(); }
    public boolean isLowStock() { return quantity <= minimumQuantity; }
}
