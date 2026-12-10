package br.com.forjaflow.marketplace.adapter.inbound.web.dto;

import br.com.forjaflow.marketplace.domain.MarketplaceOrderStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull MarketplaceOrderStatus status) {
}
