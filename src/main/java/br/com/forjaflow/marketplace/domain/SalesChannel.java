package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import br.com.forjaflow.shared.persistence.AuditedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;

@Entity
@Table(name = "marketplace_channels")
@Getter
public class SalesChannel extends AuditedEntity {
    @Column(nullable = false, unique = true, length = 40)
    private String name;
    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;
    @Column(name = "commission_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal commissionPercent;
    @Column(name = "fixed_fee", nullable = false, precision = 14, scale = 2)
    private BigDecimal fixedFee;
    @Column(name = "free_shipping_percent", nullable = false, precision = 7, scale = 4)
    private BigDecimal freeShippingPercent;
    @Column(nullable = false)
    private boolean active = true;
    protected SalesChannel() {
    }

    public SalesChannel(String name, String displayName, BigDecimal commissionPercent,
                        BigDecimal fixedFee, BigDecimal freeShippingPercent) {
        this.name = requireText(name, ValidationFieldLabels.CHANNEL_CODE).toUpperCase(java.util.Locale.ROOT);
        this.displayName = requireText(displayName, ValidationFieldLabels.CHANNEL_NAME);
        this.commissionPercent = percent(commissionPercent);
        this.fixedFee = nonNegative(fixedFee, ValidationFieldLabels.FIXED_FEE);
        this.freeShippingPercent = percent(freeShippingPercent);
    }

    public void updateFees(BigDecimal commission, BigDecimal fee, BigDecimal shipping) {
        commissionPercent = percent(commission);
        fixedFee = nonNegative(fee, ValidationFieldLabels.FIXED_FEE);
        freeShippingPercent = percent(shipping);
    }

    private static BigDecimal percent(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(ErrorMessages.PERCENTAGE_OUT_OF_RANGE);
        }
        return value;
    }

    private static BigDecimal nonNegative(BigDecimal value, String field) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_CANNOT_BE_NEGATIVE, field));
        }
        return value;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, field));
        }
        return value.trim();
    }

}
