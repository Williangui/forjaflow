package br.com.forjaflow.marketplace.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;

public record WebhookRequest(@NotBlank String externalEventId, @NotBlank String eventType,
                             @NotBlank String payload) {
}
