package br.com.forjaflow.marketplace.application;

import br.com.forjaflow.marketplace.application.port.outbound.WebhookEventPort;
import br.com.forjaflow.marketplace.domain.WebhookEvent;
import br.com.forjaflow.marketplace.domain.WebhookEventStatus;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WebhookEventQueue {
    private static final Duration PROCESSING_TIMEOUT = Duration.ofMinutes(5);
    private final WebhookEventPort events;

    @Transactional
    public Optional<UUID> claimNext() {
        recoverStalledEvents();
        Optional<WebhookEvent> next = events.findFirstByStatusOrderByReceivedAtAsc(WebhookEventStatus.RECEIVED);
        if (next.isEmpty()) {
            return Optional.empty();
        }
        WebhookEvent event = next.get();
        event.beginProcessing();
        events.save(event);
        return Optional.of(event.getId());
    }

    @Transactional
    public void markFailed(UUID eventId, String reason) {
        WebhookEvent event = events.findByIdForUpdate(eventId)
                .orElseThrow(() -> new EntityNotFoundException(
                        ErrorMessages.format(ErrorMessages.WEBHOOK_EVENT_NOT_FOUND, eventId)));
        event.markFailed(reason);
        events.save(event);
    }

    private void recoverStalledEvents() {
        List<WebhookEvent> stalled = events.findByStatusAndProcessingAtBefore(
                WebhookEventStatus.PROCESSING, Instant.now().minus(PROCESSING_TIMEOUT));
        for (WebhookEvent event : stalled) {
            event.recoverProcessing();
            events.save(event);
        }
    }
}
