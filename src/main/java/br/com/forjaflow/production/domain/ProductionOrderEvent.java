package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.persistence.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "production_order_events")
public class ProductionOrderEvent extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "production_order_id", nullable = false)
    private ProductionOrder productionOrder;
    @Column(name = "previous_status", length = 24)
    private String previousStatus;
    @Column(name = "new_status", nullable = false, length = 24)
    private String newStatus;
    @Column(length = 500)
    private String note;

    protected ProductionOrderEvent() {
    }

    public ProductionOrderEvent(ProductionOrder order, ProductionStatus previous, ProductionStatus next, String note) {
        productionOrder = order;
        previousStatus = previous == null ? null : previous.name();
        newStatus = next.name();
        this.note = note;
    }

}
