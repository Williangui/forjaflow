package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import br.com.forjaflow.catalog.domain.ProductVariation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "finished_goods_movements")
public class FinishedGoodsMovement extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variation_id", nullable = false)
    private ProductVariation variation;
    @Enumerated(EnumType.STRING) @Column(name = "movement_type", nullable = false, length = 20)
    private FinishedGoodsMovementType movementType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 3)
    private FinishedGoodsMovementDirection direction;
    @Column(nullable = false) private int quantity;
    @Column(name = "reference_type", length = 80) private String referenceType;
    @Column(name = "reference_id") private UUID referenceId;
    @Column(length = 500) private String note;

    protected FinishedGoodsMovement() {
    }

    public FinishedGoodsMovement(ProductVariation variation, FinishedGoodsMovementType movementType,
                                 FinishedGoodsMovementDirection direction, int quantity,
                                 String referenceType, UUID referenceId, String note) {
        if (quantity <= 0) throw new IllegalArgumentException(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        this.variation = variation;
        this.movementType = movementType;
        this.direction = direction;
        this.quantity = quantity;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.note = note;
    }

}
