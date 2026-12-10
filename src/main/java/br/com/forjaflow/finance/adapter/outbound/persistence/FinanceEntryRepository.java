package br.com.forjaflow.finance.adapter.outbound.persistence;

import br.com.forjaflow.finance.application.port.outbound.FinanceEntryPort;
import br.com.forjaflow.finance.domain.FinanceEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface FinanceEntryRepository extends JpaRepository<FinanceEntry, UUID>, FinanceEntryPort {
    List<FinanceEntry> findByOccurredAtGreaterThanEqualAndOccurredAtLessThan(Instant from, Instant to);
}
