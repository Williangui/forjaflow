package br.com.forjaflow.finance.application.port.outbound;

import br.com.forjaflow.finance.domain.FinanceEntry;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface FinanceEntryPort extends CrudRepositoryPort<FinanceEntry, UUID> {
    List<FinanceEntry> findByOccurredAtGreaterThanEqualAndOccurredAtLessThan(Instant from, Instant to);
}
