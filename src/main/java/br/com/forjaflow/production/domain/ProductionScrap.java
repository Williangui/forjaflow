package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import br.com.forjaflow.inventory.domain.FilamentSpool;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "production_scrap")
public class ProductionScrap extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_order_id") private ProductionOrder productionOrder;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spool_id") private FilamentSpool spool;
    @Column(nullable = false, precision = 12, scale = 3) private BigDecimal grams;
    @Column(nullable = false, length = 500) private String reason;

    protected ProductionScrap() {
    }

    public ProductionScrap(ProductionOrder productionOrder, FilamentSpool spool, BigDecimal grams, String reason) {
        if (grams == null || grams.signum() <= 0) throw new IllegalArgumentException(ErrorMessages.SCRAP_GRAMS_MUST_BE_POSITIVE);
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException(ErrorMessages.SCRAP_REASON_REQUIRED);
        this.productionOrder = productionOrder;
        this.spool = spool;
        this.grams = grams;
        this.reason = reason.trim();
    }

}
