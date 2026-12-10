package br.com.forjaflow.shared.domain;

import br.com.forjaflow.shared.BusinessCodes;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

public record Money(BigDecimal amount, Currency currency) {
    public Money {
        Objects.requireNonNull(amount, ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, ValidationFieldLabels.AMOUNT));
        Objects.requireNonNull(currency, ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, ValidationFieldLabels.CURRENCY));
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(ErrorMessages.AMOUNT_CANNOT_BE_NEGATIVE);
        }
    }

    public static Money brl(String amount) {
        return new Money(new BigDecimal(amount), Currency.getInstance(BusinessCodes.BRAZILIAN_REAL));
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money multiply(BigDecimal multiplier) {
        Objects.requireNonNull(multiplier, ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, ValidationFieldLabels.MULTIPLIER));
        return new Money(amount.multiply(multiplier), currency);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(ErrorMessages.CURRENCY_MISMATCH);
        }
    }
}
