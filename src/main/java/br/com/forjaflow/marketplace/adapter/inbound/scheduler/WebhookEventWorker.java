package br.com.forjaflow.marketplace.adapter.inbound.scheduler;

import br.com.forjaflow.marketplace.application.MarketplaceWebhookProcessor;
import br.com.forjaflow.marketplace.application.WebhookEventQueue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookEventWorker {
    private static final int MAX_EVENTS_PER_POLL = 50;
    private final WebhookEventQueue queue;
    private final MarketplaceWebhookProcessor processor;

    @Scheduled(fixedDelayString = "${forjaflow.marketplace.webhooks.poll-interval:1000}")
    public void processPendingEvents() {
        for (int processed = 0; processed < MAX_EVENTS_PER_POLL; processed++) {
            var nextEvent = queue.claimNext();
            if (nextEvent.isEmpty()) {
                return;
            }
            UUID eventId = nextEvent.get();
            try {
                processor.process(eventId);
            } catch (RuntimeException exception) {
                queue.markFailed(eventId, exception.getMessage());
                log.warn("Marketplace webhook processing failed for event {}", eventId, exception);
            }
        }
    }
}
