package br.com.forjaflow.marketplace.adapter.inbound.web.dto;

import br.com.forjaflow.marketplace.domain.MarketplaceOrderSource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderRequest(UUID channelId, String externalOrderId, @NotNull MarketplaceOrderSource source,
                           String customerName, @Size(max = 40) String customerPhone, String customerReference,
                           Instant shippingDeadline, String notes,
                           @PositiveOrZero BigDecimal marketplaceFee, @PositiveOrZero BigDecimal shippingFee,
                           @NotEmpty List<@Valid OrderLineRequest> items) {
}
