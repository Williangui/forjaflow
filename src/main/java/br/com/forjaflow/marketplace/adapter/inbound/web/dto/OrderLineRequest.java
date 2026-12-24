package br.com.forjaflow.marketplace.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderLineRequest(@NotNull UUID variationId, @Positive int quantity,
                               @NotNull @PositiveOrZero BigDecimal unitPrice,
                               @Positive Integer plannedPrintMinutes) {
    public OrderLineRequest(UUID variationId, int quantity, BigDecimal unitPrice) {
        this(variationId, quantity, unitPrice, null);
    }
}
