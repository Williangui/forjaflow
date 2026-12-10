package br.com.forjaflow.marketplace.application.port.outbound;

import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MarketplaceOrderPort extends CrudRepositoryPort<MarketplaceOrder, UUID> {
    List<MarketplaceOrder> findAllByOrderByCreatedAtDesc();

    List<MarketplaceOrder> findByStatusOrderByShippingDeadlineAsc(MarketplaceOrderStatus status);

    Optional<MarketplaceOrder> findByChannelIdAndExternalOrderId(UUID channelId, String externalOrderId);
}
