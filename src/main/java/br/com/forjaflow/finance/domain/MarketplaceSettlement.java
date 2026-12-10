package br.com.forjaflow.finance.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.SalesChannel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "marketplace_settlements", uniqueConstraints = @UniqueConstraint(
        name = "uk_marketplace_settlement", columnNames = {"channel_id", "external_settlement_id"}))
@Getter
public class MarketplaceSettlement extends CreatedEntity {
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false) private SalesChannel channel;
    @Column(name = "external_settlement_id", nullable = false, length = 160) private String externalSettlementId;
    @Column(name = "gross_amount", nullable = false, precision = 14, scale = 2) private BigDecimal grossAmount;
    @Column(name = "fees_amount", nullable = false, precision = 14, scale = 2) private BigDecimal feesAmount;
    @Column(name = "shipping_amount", nullable = false, precision = 14, scale = 2) private BigDecimal shippingAmount;
    @Column(name = "refunds_amount", nullable = false, precision = 14, scale = 2) private BigDecimal refundsAmount;
    @Column(name = "net_amount", nullable = false, precision = 14, scale = 2) private BigDecimal netAmount;
    @Column(name = "paid_at") private Instant paidAt;
    @Column(nullable = false) private boolean reconciled;
    @Column(length = 500) private String notes;
    @Getter(AccessLevel.NONE)
    @ManyToMany
    @JoinTable(name = "marketplace_settlement_orders",
            joinColumns = @JoinColumn(name = "settlement_id"), inverseJoinColumns = @JoinColumn(name = "order_id"))
    private Set<MarketplaceOrder> orders = new HashSet<>();

    protected MarketplaceSettlement() {
    }

    public MarketplaceSettlement(SalesChannel channel, String externalSettlementId, BigDecimal grossAmount,
                                 BigDecimal feesAmount, BigDecimal shippingAmount, BigDecimal refundsAmount,
                                 Instant paidAt, String notes) {
        if (externalSettlementId == null || externalSettlementId.isBlank()) throw new IllegalArgumentException(ErrorMessages.SETTLEMENT_ID_REQUIRED);
        this.channel = channel;
        this.externalSettlementId = externalSettlementId;
        this.grossAmount = nonNegative(grossAmount);
        this.feesAmount = nonNegative(feesAmount);
        this.shippingAmount = nonNegative(shippingAmount);
        this.refundsAmount = nonNegative(refundsAmount);
        this.netAmount = this.grossAmount.subtract(this.feesAmount).subtract(this.shippingAmount).subtract(this.refundsAmount);
        this.paidAt = paidAt;
        this.notes = notes;
    }

    public void addOrder(MarketplaceOrder order) { orders.add(order); }
    public void reconcile() { reconciled = true; }
    public UUID getChannelId() { return channel.getId(); }
    private static BigDecimal nonNegative(BigDecimal amount) {
        if (amount == null || amount.signum() < 0) throw new IllegalArgumentException(ErrorMessages.SETTLEMENT_AMOUNTS_CANNOT_BE_NEGATIVE);
        return amount;
    }
}
