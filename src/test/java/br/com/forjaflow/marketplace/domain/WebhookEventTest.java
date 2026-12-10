package br.com.forjaflow.marketplace.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookEventTest {
    @Test
    void processesEventsAndTracksAttemptsAndTimestamps() {
        WebhookEvent event = new WebhookEvent(null, "event-1", "order.updated", "{}");
        event.onCreate();

        assertThat(event.getStatus()).isEqualTo(WebhookEventStatus.RECEIVED);
        assertThat(event.getReceivedAt()).isNotNull();
        event.beginProcessing();
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThatThrownBy(event::beginProcessing)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.WEBHOOK_ALREADY_HANDLED);

        event.markProcessed();
        assertThat(event.getStatus()).isEqualTo(WebhookEventStatus.PROCESSED);
        assertThat(event.getProcessedAt()).isNotNull();
        assertThatThrownBy(event::beginProcessing)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.WEBHOOK_ALREADY_HANDLED);
    }

    @Test
    void recordsFailuresAndAllowsRetryAfterFailure() {
        WebhookEvent event = new WebhookEvent(null, "event-2", "order.updated", "{}");
        event.beginProcessing();
        event.markFailed(null);
        assertThat(event.getStatus()).isEqualTo(WebhookEventStatus.FAILED);

        event.beginProcessing();
        event.markFailed("Marketplace temporarily unavailable");
        assertThat(event.getStatus()).isEqualTo(WebhookEventStatus.FAILED);
        assertThat(event.getAttempts()).isEqualTo(2);
    }

    @Test
    void rejectsInvalidInputAndTransitionsOutsideProcessing() {
        assertThatThrownBy(() -> new WebhookEvent(null, " ", "event", "{}"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.WEBHOOK_FIELDS_REQUIRED);
        WebhookEvent event = new WebhookEvent(null, "event-3", "order.updated", "{}");
        assertThatThrownBy(event::markProcessed)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.WEBHOOK_NOT_PROCESSING);
        assertThatThrownBy(() -> event.markFailed("error"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.WEBHOOK_NOT_PROCESSING);
    }
}
