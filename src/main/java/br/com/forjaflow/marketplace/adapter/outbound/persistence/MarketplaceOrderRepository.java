package br.com.forjaflow.marketplace.adapter.outbound.persistence;

import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderPort;
import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MarketplaceOrderRepository extends JpaRepository<MarketplaceOrder, UUID>, MarketplaceOrderPort {
    List<MarketplaceOrder> findByStatusOrderByShippingDeadlineAsc(MarketplaceOrderStatus status);

    @Query("select order from MarketplaceOrder order where order.channel.id = :channelId "
            + "and order.externalOrderId = :externalOrderId")
    Optional<MarketplaceOrder> findByChannelIdAndExternalOrderId(UUID channelId, String externalOrderId);
}
