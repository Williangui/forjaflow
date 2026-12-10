package br.com.forjaflow.marketplace.application.dto;

import br.com.forjaflow.marketplace.domain.SalesChannel;

import java.math.BigDecimal;
import java.util.UUID;

public record ChannelView(UUID id, String name, String displayName, BigDecimal commissionPercent,
                         BigDecimal fixedFee, BigDecimal freeShippingPercent, boolean active) {
    public static ChannelView from(SalesChannel channel) {
        return new ChannelView(channel.getId(), channel.getName(), channel.getDisplayName(),
                channel.getCommissionPercent(), channel.getFixedFee(), channel.getFreeShippingPercent(),
                channel.isActive());
    }
}
