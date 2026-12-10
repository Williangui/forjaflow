package br.com.forjaflow.catalog.application.port.outbound;

import br.com.forjaflow.catalog.domain.PricingSettings;

import java.util.Optional;

public interface PricingSettingsPort {
    Optional<PricingSettings> findById(Long id);
}
