package br.com.forjaflow.inventory.domain;

import br.com.forjaflow.shared.persistence.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_movements")
@Getter
public class StockMovement extends CreatedEntity {

    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "spool_id", nullable = false)
    private FilamentSpool spool;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 20)
    private StockMovementType type;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal grams;

    @Column(length = 3)
    private String direction;

    @Column(name = "reference_type", length = 80)
    private String referenceType;

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(length = 500)
    private String note;

    protected StockMovement() {
    }

    public StockMovement(
            FilamentSpool spool,
            StockMovementType type,
            BigDecimal grams,
            String direction,
            String referenceType,
            UUID referenceId,
            String note
    ) {
        this.spool = spool;
        this.type = type;
        this.grams = grams;
        this.direction = direction;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.note = note;
    }

    public UUID getSpoolId() {
        return spool.getId();
    }

}
