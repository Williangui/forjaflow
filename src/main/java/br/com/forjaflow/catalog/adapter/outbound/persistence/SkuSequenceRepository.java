package br.com.forjaflow.catalog.adapter.outbound.persistence;

import br.com.forjaflow.catalog.domain.CatalogSegment;
import br.com.forjaflow.catalog.domain.SkuSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SkuSequenceRepository extends JpaRepository<SkuSequence, java.util.UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select sequence from SkuSequence sequence where sequence.segment = :segment")
    Optional<SkuSequence> findBySegmentForUpdate(@Param("segment") CatalogSegment segment);
}
