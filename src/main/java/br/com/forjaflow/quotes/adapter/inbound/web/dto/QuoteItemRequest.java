package br.com.forjaflow.quotes.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record QuoteItemRequest(@NotBlank @Size(max = 200) String description,
                               @Positive int quantity,
                               @PositiveOrZero BigDecimal unitPrice,
                               @Positive Integer plannedPrintMinutes,
                               UUID variationId) {
    public QuoteItemRequest(String description, int quantity, BigDecimal unitPrice, UUID variationId) {
        this(description, quantity, unitPrice, null, variationId);
    }
}
