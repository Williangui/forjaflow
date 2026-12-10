package br.com.forjaflow.marketplace.application.port.outbound;

import br.com.forjaflow.marketplace.domain.SalesChannel;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.Optional;
import java.util.UUID;

public interface SalesChannelPort extends CrudRepositoryPort<SalesChannel, UUID> {
    Optional<SalesChannel> findByName(String name);
}
