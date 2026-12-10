package br.com.forjaflow.marketplace.application.port.outbound;

import br.com.forjaflow.marketplace.domain.WebhookEvent;
import br.com.forjaflow.marketplace.domain.WebhookEventStatus;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookEventPort extends CrudRepositoryPort<WebhookEvent, UUID> {
    Optional<WebhookEvent> findByChannelIdAndExternalEventId(UUID channelId, String externalEventId);

    Optional<WebhookEvent> findByIdForUpdate(UUID id);

    Optional<WebhookEvent> findFirstByStatusOrderByReceivedAtAsc(WebhookEventStatus status);

    List<WebhookEvent> findByStatusAndProcessingAtBefore(WebhookEventStatus status, Instant cutoff);
}
