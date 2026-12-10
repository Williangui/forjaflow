package br.com.forjaflow.finance.application.dto;

import br.com.forjaflow.finance.domain.FinanceEntry;
import br.com.forjaflow.finance.domain.FinanceEntryCategory;
import br.com.forjaflow.finance.domain.FinanceEntryType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record EntryView(UUID id, FinanceEntryType type, FinanceEntryCategory category, String description,
                        BigDecimal amount, String currency, Instant occurredAt) {
    public static EntryView from(FinanceEntry entry) {
        return new EntryView(entry.getId(), entry.getEntryType(), entry.getCategory(), entry.getDescription(),
                entry.getAmount(), entry.getCurrency(), entry.getOccurredAt());
    }
}
