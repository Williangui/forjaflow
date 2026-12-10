package br.com.forjaflow.finance.application;

import br.com.forjaflow.finance.domain.FinanceEntry;
import br.com.forjaflow.finance.domain.FinanceEntryCategory;
import br.com.forjaflow.finance.domain.FinanceEntryType;
import br.com.forjaflow.finance.domain.MarketplaceSettlement;
import br.com.forjaflow.finance.application.dto.EntryView;
import br.com.forjaflow.finance.application.dto.ProfitLossView;
import br.com.forjaflow.finance.application.dto.SettlementView;
import br.com.forjaflow.finance.application.port.outbound.FinanceEntryPort;
import br.com.forjaflow.finance.application.port.outbound.MarketplaceSettlementPort;
import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderPort;
import br.com.forjaflow.marketplace.application.port.outbound.SalesChannelPort;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class FinanceUseCase {
    private final FinanceEntryPort entries;
    private final MarketplaceSettlementPort settlements;
    private final SalesChannelPort channels;
    private final MarketplaceOrderPort orders;

    public EntryView createEntry(FinanceEntryType type, FinanceEntryCategory category, String description,
                                 BigDecimal amount, String currency, UUID orderId, Instant occurredAt) {
        var order = orderId == null ? null : orders.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.MARKETPLACE_ORDER_NOT_FOUND, orderId)));
        return EntryView.from(entries.save(new FinanceEntry(type, category, description, amount, currency, order, occurredAt)));
    }

    @Transactional(readOnly = true)
    public List<EntryView> listEntries(LocalDate from, LocalDate to) {
        validateRange(from, to);
        Instant start = from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return entries.findByOccurredAtGreaterThanEqualAndOccurredAtLessThan(start, end)
                .stream().map(EntryView::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ProfitLossView> profitLoss(LocalDate from, LocalDate to) {
        return listEntries(from, to).stream().collect(Collectors.groupingBy(EntryView::currency))
                .entrySet().stream().map(entry -> {
                    BigDecimal income = entry.getValue().stream()
                            .filter(item -> item.type() == FinanceEntryType.INCOME)
                            .map(EntryView::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal expense = entry.getValue().stream()
                            .filter(item -> item.type() == FinanceEntryType.EXPENSE)
                            .map(EntryView::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new ProfitLossView(entry.getKey(), income, expense, income.subtract(expense));
                }).sorted(java.util.Comparator.comparing(ProfitLossView::currency)).toList();
    }

    public SettlementView createSettlement(UUID channelId, String externalId, BigDecimal gross, BigDecimal fees,
                                           BigDecimal shipping, BigDecimal refunds, Instant paidAt, String notes,
                                           List<UUID> orderIds) {
        var channel = channels.findById(channelId)
                .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                        ErrorMessages.SALES_CHANNEL_NOT_FOUND, channelId)));
        MarketplaceSettlement settlement = new MarketplaceSettlement(channel, externalId, gross, fees, shipping, refunds, paidAt, notes);
        for (UUID id : orderIds == null ? List.<UUID>of() : orderIds) {
            settlement.addOrder(orders.findById(id)
                    .orElseThrow(() -> new EntityNotFoundException(ErrorMessages.format(
                            ErrorMessages.MARKETPLACE_ORDER_NOT_FOUND, id))));
        }
        return SettlementView.from(settlements.save(settlement));
    }

    @Transactional(readOnly = true)
    public List<SettlementView> listSettlements() {
        return settlements.findAllByOrderByCreatedAtDesc()
                .stream().map(SettlementView::from).toList();
    }

    private static void validateRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException(ErrorMessages.FINANCE_DATE_RANGE_INVALID);
        }
    }

}
