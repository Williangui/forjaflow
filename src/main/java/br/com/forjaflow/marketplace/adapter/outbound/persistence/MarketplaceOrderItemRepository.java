package br.com.forjaflow.marketplace.adapter.outbound.persistence;

import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderItemPort;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MarketplaceOrderItemRepository extends JpaRepository<MarketplaceOrderItem, UUID>, MarketplaceOrderItemPort {
}
