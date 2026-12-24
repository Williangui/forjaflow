package br.com.forjaflow.quotes.adapter.outbound.persistence;

import br.com.forjaflow.quotes.domain.QuoteNumberSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface QuoteNumberSequenceRepository extends JpaRepository<QuoteNumberSequence, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select sequence from QuoteNumberSequence sequence")
    Optional<QuoteNumberSequence> findForCurrentCompanyUpdate();
}
