package br.com.forjaflow.marketplace.adapter.outbound.persistence;

import br.com.forjaflow.marketplace.application.port.outbound.WebhookEventPort;
import br.com.forjaflow.marketplace.domain.WebhookEvent;
import br.com.forjaflow.marketplace.domain.WebhookEventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID>, WebhookEventPort {
    Optional<WebhookEvent> findByChannelIdAndExternalEventId(UUID channelId, String externalEventId);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from WebhookEvent event where event.id = :id")
    Optional<WebhookEvent> findByIdForUpdate(@Param("id") UUID id);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<WebhookEvent> findFirstByStatusOrderByReceivedAtAsc(WebhookEventStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<WebhookEvent> findByStatusAndProcessingAtBefore(WebhookEventStatus status, Instant cutoff);
}
