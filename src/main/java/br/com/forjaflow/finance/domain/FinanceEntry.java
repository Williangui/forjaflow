package br.com.forjaflow.finance.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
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

@Entity
@Table(name = "finance_entries")
@Getter
public class FinanceEntry extends CreatedEntity {
    @Enumerated(EnumType.STRING) @Column(name = "entry_type", nullable = false, length = 16) private FinanceEntryType entryType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private FinanceEntryCategory category;
    @Column(nullable = false, length = 240) private String description;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 3) private String currency = BusinessCodes.BRAZILIAN_REAL;
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id") private MarketplaceOrder order;
    @Column(name = "occurred_at", nullable = false) private Instant occurredAt;

    protected FinanceEntry() {
    }

    public FinanceEntry(FinanceEntryType entryType, FinanceEntryCategory category, String description, BigDecimal amount,
                        String currency, MarketplaceOrder order, Instant occurredAt) {
        if (description == null || description.isBlank()) throw new IllegalArgumentException(ErrorMessages.DESCRIPTION_REQUIRED);
        if (amount == null || amount.signum() < 0) throw new IllegalArgumentException(ErrorMessages.AMOUNT_CANNOT_BE_NEGATIVE);
        String normalizedCurrency = currency == null ? BusinessCodes.BRAZILIAN_REAL : currency;
        if (normalizedCurrency.length() != 3) throw new IllegalArgumentException(ErrorMessages.CURRENCY_MUST_BE_ISO_4217);
        this.entryType = entryType;
        this.category = category;
        this.description = description.trim();
        this.amount = amount;
        this.currency = normalizedCurrency.toUpperCase(java.util.Locale.ROOT);
        this.order = order;
        this.occurredAt = java.util.Objects.requireNonNull(occurredAt, ErrorMessages.OCCURRENCE_DATE_REQUIRED);
    }

}
