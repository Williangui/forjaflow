package br.com.forjaflow.finance.application.dto;

import br.com.forjaflow.finance.domain.MarketplaceSettlement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SettlementView(UUID id, UUID channelId, String externalSettlementId, BigDecimal grossAmount,
                             BigDecimal feesAmount, BigDecimal shippingAmount, BigDecimal refundsAmount,
                             BigDecimal netAmount, Instant paidAt) {
    public static SettlementView from(MarketplaceSettlement settlement) {
        return new SettlementView(settlement.getId(), settlement.getChannelId(),
                settlement.getExternalSettlementId(), settlement.getGrossAmount(), settlement.getFeesAmount(),
                settlement.getShippingAmount(), settlement.getRefundsAmount(), settlement.getNetAmount(),
                settlement.getPaidAt());
    }
}
