package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.AccessLevel;

@Entity
@Table(name = "production_orders")
@Getter
public class ProductionOrder extends AuditedEntity {
    @Column(name = "order_number", nullable = false, unique = true, length = 40)
    private String orderNumber;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", unique = true)
    private MarketplaceOrderItem orderItem;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variation_id", nullable = false)
    private ProductVariation variation;
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "printer_id")
    private Printer printer;
    @Column(nullable = false)
    private int quantity;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ProductionStatus status;
    @Column(name = "due_at")
    private Instant dueAt;
    @Column(name = "planned_print_minutes")
    private Integer plannedPrintMinutes;
    @Column(name = "actual_print_minutes")
    private Integer actualPrintMinutes;
    @Column(length = 1000)
    private String notes;
    protected ProductionOrder() {
    }

    public ProductionOrder(String orderNumber, MarketplaceOrderItem orderItem, ProductVariation variation,
                           int quantity, Instant dueAt, Integer plannedPrintMinutes, String notes) {
        if (orderNumber == null || orderNumber.isBlank()) throw new IllegalArgumentException(ErrorMessages.PRODUCTION_ORDER_NUMBER_REQUIRED);
        if (quantity <= 0) throw new IllegalArgumentException(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        if (plannedPrintMinutes != null && plannedPrintMinutes <= 0) {
            throw new IllegalArgumentException(ErrorMessages.PRINT_MINUTES_MUST_BE_POSITIVE);
        }
        if (orderItem != null && (!orderItem.getVariation().getId().equals(variation.getId())
                || orderItem.getQuantity() != quantity)) {
            throw new IllegalArgumentException(ErrorMessages.PRODUCTION_ORDER_MATCH_INVALID);
        }
        this.orderNumber = orderNumber;
        this.orderItem = orderItem;
        this.variation = variation;
        this.quantity = quantity;
        this.dueAt = dueAt;
        this.plannedPrintMinutes = plannedPrintMinutes;
        this.notes = notes;
        this.status = variation.getSegment() == CatalogSegment.PERSONALIZADOS || plannedPrintMinutes != null
                ? ProductionStatus.QUEUED : ProductionStatus.AWAITING_SLICING;
    }

    public void assignPrinter(Printer printer) {
        if (status == ProductionStatus.SHIPPED || status == ProductionStatus.CANCELLED) {
            throw new IllegalArgumentException(ErrorMessages.PRODUCTION_ORDER_CLOSED);
        }
        this.printer = printer;
    }

    public ProductionStatus transitionTo(ProductionStatus next, String note) {
        ProductionStatus previous = status;
        boolean valid = switch (status) {
            case AWAITING_SLICING -> next == ProductionStatus.QUEUED || next == ProductionStatus.CANCELLED;
            case QUEUED -> next == ProductionStatus.PRINTING || next == ProductionStatus.CANCELLED;
            case PRINTING -> next == ProductionStatus.POST_PROCESSING || next == ProductionStatus.CANCELLED;
            case POST_PROCESSING -> next == ProductionStatus.PACKING || next == ProductionStatus.CANCELLED;
            case PACKING -> next == ProductionStatus.READY_FOR_PICKUP || next == ProductionStatus.CANCELLED;
            case READY_FOR_PICKUP -> next == ProductionStatus.SHIPPED || next == ProductionStatus.CANCELLED;
            case SHIPPED, CANCELLED -> false;
        };
        if (!valid) throw new IllegalArgumentException(ErrorMessages.format(
                ErrorMessages.PRODUCTION_TRANSITION_INVALID, status, next));
        status = next;
        return previous;
    }

    public void recordActualPrintMinutes(int minutes) {
        if (minutes <= 0) throw new IllegalArgumentException(ErrorMessages.ACTUAL_PRINT_MINUTES_MUST_BE_POSITIVE);
        actualPrintMinutes = minutes;
    }

    public UUID getVariationId() { return variation.getId(); }
    public UUID getPrinterId() { return printer == null ? null : printer.getId(); }
}
