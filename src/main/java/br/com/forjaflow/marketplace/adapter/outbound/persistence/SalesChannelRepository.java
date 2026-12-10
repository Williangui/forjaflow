package br.com.forjaflow.marketplace.adapter.outbound.persistence;

import br.com.forjaflow.marketplace.application.port.outbound.SalesChannelPort;
import br.com.forjaflow.marketplace.domain.SalesChannel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SalesChannelRepository extends JpaRepository<SalesChannel, UUID>, SalesChannelPort {
    Optional<SalesChannel> findByName(String name);
}
