package br.com.forjaflow.marketplace.adapter.inbound.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record ChannelRequest(@NotBlank String name, @NotBlank String displayName,
                             @PositiveOrZero BigDecimal commissionPercent,
                             @PositiveOrZero BigDecimal fixedFee,
                             @PositiveOrZero BigDecimal freeShippingPercent) {
}
