package br.com.forjaflow.production.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.UUID;

public record ProductionRequest(@NotBlank String orderNumber, @NotNull UUID variationId, UUID orderItemId,
                                @Positive int quantity, Instant dueAt, @Positive Integer plannedPrintMinutes,
                                String notes) {
}
