package br.com.forjaflow.marketplace.application.port.outbound;

import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.UUID;

public interface MarketplaceOrderItemPort extends CrudRepositoryPort<MarketplaceOrderItem, UUID> {
}
