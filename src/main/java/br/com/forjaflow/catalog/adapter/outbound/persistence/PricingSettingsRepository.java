package br.com.forjaflow.catalog.adapter.outbound.persistence;

import br.com.forjaflow.catalog.application.port.outbound.PricingSettingsPort;
import br.com.forjaflow.catalog.domain.PricingSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PricingSettingsRepository extends JpaRepository<PricingSettings, Long>, PricingSettingsPort {
}
