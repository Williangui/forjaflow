package br.com.forjaflow.quotes.application.port.outbound;

import java.util.UUID;

public interface QuoteNumberSequencePort {
    void initializeForCompany(UUID companyId);
}
