package br.com.forjaflow.catalog.adapter.outbound.persistence;

import br.com.forjaflow.catalog.application.port.outbound.SkuSequencePort;
import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.SkuSequence;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class SkuSequencePersistenceAdapter implements SkuSequencePort {
    private final SkuSequenceRepository sequences;
    private final JdbcTemplate jdbc;

    @Override
    public Optional<SkuSequence> findBySegmentForUpdate(CatalogSegment segment) {
        return sequences.findBySegmentForUpdate(segment);
    }

    @Override
    public void initializeForCompany(UUID companyId) {
        insertSequence(companyId, CatalogSegment.IMPRESSAO_3D);
        insertSequence(companyId, CatalogSegment.PERSONALIZADOS);
    }

    private void insertSequence(UUID companyId, CatalogSegment segment) {
        jdbc.update("""
                INSERT INTO catalog_sku_sequences (id, company_id, segment, next_value)
                VALUES (?, ?, ?, 0)
                """, UUID.randomUUID(), companyId, segment.name());
    }
}
