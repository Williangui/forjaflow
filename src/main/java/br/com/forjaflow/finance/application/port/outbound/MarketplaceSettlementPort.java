package br.com.forjaflow.finance.application.port.outbound;

import br.com.forjaflow.finance.domain.MarketplaceSettlement;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.List;
import java.util.UUID;

public interface MarketplaceSettlementPort extends CrudRepositoryPort<MarketplaceSettlement, UUID> {
    List<MarketplaceSettlement> findAllByOrderByCreatedAtDesc();
}
