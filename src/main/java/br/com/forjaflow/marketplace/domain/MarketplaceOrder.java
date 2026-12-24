package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import br.com.forjaflow.catalog.domain.ProductVariation;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;

@Entity
@Table(name = "marketplace_orders")
@Getter
public class MarketplaceOrder extends AuditedEntity {
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "channel_id")
    private SalesChannel channel;
    @Column(name = "external_order_id", length = 160)
    private String externalOrderId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MarketplaceOrderSource source;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private MarketplaceOrderStatus status = MarketplaceOrderStatus.RECEIVED;
    @Column(name = "customer_name", length = 200)
    private String customerName;
    @Column(name = "customer_phone", length = 40)
    private String customerPhone;
    @Column(name = "customer_reference", length = 200)
    private String customerReference;
    @Column(name = "gross_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal grossAmount;
    @Column(name = "marketplace_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal marketplaceFee;
    @Column(name = "shipping_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal shippingFee;
    @Column(name = "net_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal netAmount;
    @Column(name = "shipping_deadline")
    private Instant shippingDeadline;
    @Column(name = "shipping_label_key", length = 500)
    private String shippingLabelKey;
    @Column(length = 1000)
    private String notes;
    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MarketplaceOrderItem> items = new ArrayList<>();

    protected MarketplaceOrder() {
    }

    public MarketplaceOrder(SalesChannel channel, String externalOrderId, MarketplaceOrderSource source,
                            String customerName, String customerReference, Instant shippingDeadline, String notes) {
        this(channel, externalOrderId, source, customerName, null, customerReference, shippingDeadline, notes);
    }

    public MarketplaceOrder(SalesChannel channel, String externalOrderId, MarketplaceOrderSource source,
                            String customerName, String customerPhone, String customerReference,
                            Instant shippingDeadline, String notes) {
        this.channel = channel;
        this.externalOrderId = externalOrderId;
        this.source = java.util.Objects.requireNonNull(source, ErrorMessages.ORDER_SOURCE_REQUIRED);
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerReference = customerReference;
        this.shippingDeadline = shippingDeadline;
        this.notes = notes;
        grossAmount = BigDecimal.ZERO;
        marketplaceFee = BigDecimal.ZERO;
        shippingFee = BigDecimal.ZERO;
        netAmount = BigDecimal.ZERO;
    }

    public void addItem(ProductVariation variation, int quantity, BigDecimal unitPrice) {
        addItem(variation, quantity, unitPrice, null);
    }

    public void addItem(ProductVariation variation, int quantity, BigDecimal unitPrice, Integer plannedPrintMinutes) {
        MarketplaceOrderItem item = new MarketplaceOrderItem(this, variation, quantity, unitPrice, plannedPrintMinutes);
        items.add(item);
        grossAmount = grossAmount.add(item.getLineTotal());
        recalculateNet();
    }

    public void setFees(BigDecimal marketplaceFee, BigDecimal shippingFee) {
        this.marketplaceFee = nonNegative(marketplaceFee, ValidationFieldLabels.MARKETPLACE_FEE);
        this.shippingFee = nonNegative(shippingFee, ValidationFieldLabels.SHIPPING_FEE);
        recalculateNet();
    }

    public void updateDetails(SalesChannel channel, String externalOrderId, MarketplaceOrderSource source,
                              String customerName, String customerReference, Instant shippingDeadline, String notes) {
        updateDetails(channel, externalOrderId, source, customerName, customerPhone, customerReference,
                shippingDeadline, notes);
    }

    public void updateDetails(SalesChannel channel, String externalOrderId, MarketplaceOrderSource source,
                              String customerName, String customerPhone, String customerReference,
                              Instant shippingDeadline, String notes) {
        this.channel = channel;
        this.externalOrderId = externalOrderId;
        this.source = java.util.Objects.requireNonNull(source, ErrorMessages.ORDER_SOURCE_REQUIRED);
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerReference = customerReference;
        this.shippingDeadline = shippingDeadline;
        this.notes = notes;
    }

    public void prepareForEditing() {
        if (status != MarketplaceOrderStatus.RECEIVED && status != MarketplaceOrderStatus.APPROVED) {
            throw new IllegalArgumentException(ErrorMessages.format(
                    ErrorMessages.ORDER_STATUS_TRANSITION_INVALID, status, MarketplaceOrderStatus.RECEIVED));
        }
        status = MarketplaceOrderStatus.RECEIVED;
    }

    public void clearItems() {
        items.clear();
        grossAmount = BigDecimal.ZERO;
        recalculateNet();
    }

    public void transitionTo(MarketplaceOrderStatus next) {
        boolean valid = switch (status) {
            case RECEIVED -> next == MarketplaceOrderStatus.APPROVED || next == MarketplaceOrderStatus.CANCELLED;
            case APPROVED -> next == MarketplaceOrderStatus.IN_PRODUCTION || next == MarketplaceOrderStatus.CANCELLED;
            case IN_PRODUCTION -> next == MarketplaceOrderStatus.READY_TO_SHIP || next == MarketplaceOrderStatus.CANCELLED;
            case READY_TO_SHIP -> next == MarketplaceOrderStatus.SHIPPED || next == MarketplaceOrderStatus.CANCELLED;
            case SHIPPED -> next == MarketplaceOrderStatus.REFUNDED;
            case CANCELLED, REFUNDED -> false;
        };
        if (!valid) throw new IllegalArgumentException(ErrorMessages.format(
                ErrorMessages.ORDER_STATUS_TRANSITION_INVALID, status, next));
        status = next;
    }

    private void recalculateNet() {
        netAmount = grossAmount.subtract(marketplaceFee).subtract(shippingFee).max(BigDecimal.ZERO);
    }

    public SalesChannel getChannel() {
        return channel;
    }

    private static BigDecimal nonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_CANNOT_BE_NEGATIVE, field));
        }
        return value;
    }

    public List<MarketplaceOrderItem> getItems() { return List.copyOf(items); }
}
