package br.com.forjaflow.catalog.application.port.outbound;

import br.com.forjaflow.catalog.domain.PersonalizedPricing;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.Optional;
import java.util.UUID;

public interface PersonalizedPricingPort extends CrudRepositoryPort<PersonalizedPricing, UUID> {
    Optional<PersonalizedPricing> findByProductId(UUID productId);
}
