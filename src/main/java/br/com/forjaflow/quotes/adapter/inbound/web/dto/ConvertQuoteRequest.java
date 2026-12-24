package br.com.forjaflow.quotes.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ConvertQuoteRequest(@NotEmpty List<@Valid ItemMapping> items) {
    public record ItemMapping(@NotNull UUID quoteItemId, @NotNull UUID variationId) {
    }
}
