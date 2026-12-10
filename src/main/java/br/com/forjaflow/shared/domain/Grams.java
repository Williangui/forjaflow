package br.com.forjaflow.shared.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.i18n.ValidationFieldLabels;
import java.math.BigDecimal;
import java.util.Objects;

public record Grams(BigDecimal value) {
    public Grams {
        Objects.requireNonNull(value, ErrorMessages.format(ErrorMessages.FIELD_REQUIRED, ValidationFieldLabels.GRAMS_VALUE));
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(ErrorMessages.GRAMS_CANNOT_BE_NEGATIVE);
        }
    }

    public static Grams of(String value) {
        return new Grams(new BigDecimal(value));
    }

    public static Grams of(double value) {
        return new Grams(BigDecimal.valueOf(value));
    }

    public Grams subtract(Grams other) {
        if (value.compareTo(other.value) < 0) {
            throw new IllegalArgumentException(ErrorMessages.INSUFFICIENT_GRAMS);
        }
        return new Grams(value.subtract(other.value));
    }

    public Grams add(Grams other) {
        return new Grams(value.add(other.value));
    }

    public boolean isBelow(Grams threshold) {
        return value.compareTo(threshold.value) <= 0;
    }
}
