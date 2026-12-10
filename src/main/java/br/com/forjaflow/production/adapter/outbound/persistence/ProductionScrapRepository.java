package br.com.forjaflow.production.adapter.outbound.persistence;

import br.com.forjaflow.production.application.port.outbound.ProductionScrapPort;
import br.com.forjaflow.production.domain.ProductionScrap;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductionScrapRepository extends JpaRepository<ProductionScrap, UUID>, ProductionScrapPort {
}
