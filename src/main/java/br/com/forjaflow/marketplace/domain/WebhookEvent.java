package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.Instant;

@Entity
@Table(name = "webhook_events", uniqueConstraints = @UniqueConstraint(
        name = "uk_webhook_event", columnNames = {"channel_id", "external_event_id"}))
@Getter
public class WebhookEvent extends BaseEntity {
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false) private SalesChannel channel;
    @Getter(AccessLevel.NONE)
    @Column(name = "external_event_id", nullable = false, length = 200) private String externalEventId;
    @Getter(AccessLevel.NONE)
    @Column(name = "event_type", nullable = false, length = 120) private String eventType;
    @Getter(AccessLevel.NONE)
    @Column(nullable = false, columnDefinition = "TEXT") private String payload;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 16) private WebhookEventStatus status = WebhookEventStatus.RECEIVED;
    @Column(nullable = false) private int attempts;
    @Column(name = "received_at", nullable = false, updatable = false) private Instant receivedAt;
    @Column(name = "processing_at")
    private Instant processingAt;
    @Column(name = "processed_at") private Instant processedAt;
    @Getter(AccessLevel.NONE)
    @Column(name = "last_error", length = 1000) private String lastError;

    protected WebhookEvent() {
    }

    public WebhookEvent(SalesChannel channel, String eventId, String eventType, String payload) {
        if (eventId == null || eventId.isBlank() || eventType == null || eventType.isBlank()
                || payload == null || payload.isBlank()) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_FIELDS_REQUIRED);
        }
        this.channel = channel;
        this.externalEventId = eventId;
        this.eventType = eventType;
        this.payload = payload;
    }

    public void beginProcessing() {
        if (status == WebhookEventStatus.PROCESSED || status == WebhookEventStatus.PROCESSING) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_ALREADY_HANDLED);
        }
        status = WebhookEventStatus.PROCESSING;
        attempts++;
        processingAt = Instant.now();
    }

    public void markProcessed() {
        if (status != WebhookEventStatus.PROCESSING) throw new IllegalArgumentException(ErrorMessages.WEBHOOK_NOT_PROCESSING);
        status = WebhookEventStatus.PROCESSED;
        processedAt = Instant.now();
        processingAt = null;
        lastError = null;
    }

    public void markFailed(String error) {
        if (status != WebhookEventStatus.PROCESSING) throw new IllegalArgumentException(ErrorMessages.WEBHOOK_NOT_PROCESSING);
        status = WebhookEventStatus.FAILED;
        processingAt = null;
        lastError = error == null ? ErrorMessages.WEBHOOK_PROCESSING_FAILED
                : error.substring(0, Math.min(error.length(), 1000));
    }

    public void retry() {
        if (status != WebhookEventStatus.FAILED) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_RETRY_ONLY_FAILED);
        }
        status = WebhookEventStatus.RECEIVED;
        lastError = null;
    }

    public String getExternalEventId() { return externalEventId; }
    public String getEventType() { return eventType; }
    public String getPayload() { return payload; }
    public SalesChannel getChannel() { return channel; }
    public String getLastError() { return lastError; }

    public void recoverProcessing() {
        if (status != WebhookEventStatus.PROCESSING) {
            throw new IllegalArgumentException(ErrorMessages.WEBHOOK_NOT_PROCESSING);
        }
        status = WebhookEventStatus.RECEIVED;
        processingAt = null;
    }

    @PrePersist void onCreate() { receivedAt = Instant.now(); }
}
