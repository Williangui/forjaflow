package br.com.forjaflow.finance.adapter.outbound.persistence;

import br.com.forjaflow.finance.application.port.outbound.MarketplaceSettlementPort;
import br.com.forjaflow.finance.domain.MarketplaceSettlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MarketplaceSettlementRepository extends JpaRepository<MarketplaceSettlement, UUID>, MarketplaceSettlementPort {
}
