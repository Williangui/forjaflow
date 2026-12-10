package br.com.forjaflow.finance.adapter.inbound.web.dto;

import br.com.forjaflow.finance.domain.FinanceEntryCategory;
import br.com.forjaflow.finance.domain.FinanceEntryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EntryRequest(@NotNull FinanceEntryType type, @NotNull FinanceEntryCategory category,
                           @NotBlank String description, @NotNull @PositiveOrZero BigDecimal amount,
                           String currency, UUID orderId, @NotNull Instant occurredAt) {
}
