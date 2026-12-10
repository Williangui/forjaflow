package br.com.forjaflow.finance.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SettlementRequest(@NotNull UUID channelId, @NotBlank String externalSettlementId,
                                @NotNull @PositiveOrZero BigDecimal grossAmount,
                                @NotNull @PositiveOrZero BigDecimal feesAmount,
                                @NotNull @PositiveOrZero BigDecimal shippingAmount,
                                @NotNull @PositiveOrZero BigDecimal refundsAmount,
                                Instant paidAt, String notes, List<UUID> orderIds) {
}
