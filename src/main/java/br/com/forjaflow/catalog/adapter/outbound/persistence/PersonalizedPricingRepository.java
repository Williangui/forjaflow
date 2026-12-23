package br.com.forjaflow.catalog.adapter.outbound.persistence;

import br.com.forjaflow.catalog.application.port.outbound.PersonalizedPricingPort;
import br.com.forjaflow.catalog.domain.PersonalizedPricing;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PersonalizedPricingRepository extends JpaRepository<PersonalizedPricing, UUID>,
        PersonalizedPricingPort {
    @Override
    @EntityGraph(attributePaths = {"product", "supplies"})
    Optional<PersonalizedPricing> findByProductId(UUID productId);
}
