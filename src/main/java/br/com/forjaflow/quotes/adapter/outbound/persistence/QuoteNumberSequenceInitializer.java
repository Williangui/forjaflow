package br.com.forjaflow.quotes.adapter.outbound.persistence;

import br.com.forjaflow.quotes.application.port.outbound.QuoteNumberSequencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class QuoteNumberSequenceInitializer implements QuoteNumberSequencePort {
    private final JdbcTemplate jdbc;

    @Override
    public void initializeForCompany(UUID companyId) {
        jdbc.update("""
                INSERT INTO quote_number_sequences (id, company_id, next_value)
                VALUES (?, ?, 0)
                """, UUID.randomUUID(), companyId);
    }
}
