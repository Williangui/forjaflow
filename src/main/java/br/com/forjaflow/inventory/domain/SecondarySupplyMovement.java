package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "secondary_supply_movements")
public class SecondarySupplyMovement extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supply_id", nullable = false)
    private SecondarySupply supply;
    @Enumerated(EnumType.STRING) @Column(name = "movement_type", nullable = false, length = 20)
    private SecondarySupplyMovementType movementType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 3)
    private SecondarySupplyMovementDirection direction;
    @Column(nullable = false, precision = 12, scale = 3) private BigDecimal quantity;
    @Column(name = "reference_type", length = 80) private String referenceType;
    @Column(name = "reference_id") private UUID referenceId;
    @Column(length = 500) private String note;

    protected SecondarySupplyMovement() {
    }

    public SecondarySupplyMovement(SecondarySupply supply, SecondarySupplyMovementType movementType,
                                   SecondarySupplyMovementDirection direction, BigDecimal quantity,
                                   String referenceType, UUID referenceId, String note) {
        if (quantity == null || quantity.signum() <= 0) throw new IllegalArgumentException(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        this.supply = supply;
        this.movementType = movementType;
        this.direction = direction;
        this.quantity = quantity;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.note = note;
    }

}
