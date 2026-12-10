package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import br.com.forjaflow.catalog.domain.ProductVariation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.math.BigDecimal;

@Entity
@Table(name = "marketplace_order_items")
@Getter
public class MarketplaceOrderItem extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private MarketplaceOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variation_id", nullable = false)
    private ProductVariation variation;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;

    protected MarketplaceOrderItem() {
    }

    MarketplaceOrderItem(MarketplaceOrder order, ProductVariation variation, int quantity, BigDecimal unitPrice) {
        if (quantity <= 0) throw new IllegalArgumentException(ErrorMessages.QUANTITY_MUST_BE_POSITIVE);
        if (unitPrice == null || unitPrice.signum() < 0) throw new IllegalArgumentException(ErrorMessages.UNIT_PRICE_CANNOT_BE_NEGATIVE);
        this.order = order;
        this.variation = variation;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public BigDecimal getLineTotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
