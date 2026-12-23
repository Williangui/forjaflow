package br.com.forjaflow.catalog.application.port.outbound;

import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.SkuSequence;

import java.util.Optional;
import java.util.UUID;

public interface SkuSequencePort {
    Optional<SkuSequence> findBySegmentForUpdate(CatalogSegment segment);

    void initializeForCompany(UUID companyId);
}
