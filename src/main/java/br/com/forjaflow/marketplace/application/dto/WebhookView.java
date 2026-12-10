package br.com.forjaflow.marketplace.application.dto;

import br.com.forjaflow.marketplace.domain.WebhookEvent;
import br.com.forjaflow.marketplace.domain.WebhookEventStatus;

import java.time.Instant;
import java.util.UUID;

public record WebhookView(UUID id, WebhookEventStatus status, int attempts,
                          Instant receivedAt, Instant processedAt) {
    public static WebhookView from(WebhookEvent event) {
        return new WebhookView(event.getId(), event.getStatus(), event.getAttempts(),
                event.getReceivedAt(), event.getProcessedAt());
    }
}
