package br.com.forjaflow.finance.application;

import br.com.forjaflow.finance.application.port.outbound.FinanceEntryPort;
import br.com.forjaflow.finance.application.port.outbound.MarketplaceSettlementPort;
import br.com.forjaflow.finance.domain.FinanceEntry;
import br.com.forjaflow.finance.domain.FinanceEntryCategory;
import br.com.forjaflow.finance.domain.FinanceEntryType;
import br.com.forjaflow.marketplace.application.port.outbound.MarketplaceOrderPort;
import br.com.forjaflow.marketplace.application.port.outbound.SalesChannelPort;
import br.com.forjaflow.marketplace.domain.MarketplaceOrder;
import br.com.forjaflow.marketplace.domain.SalesChannel;
import br.com.forjaflow.shared.i18n.ErrorMessages;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FinanceUseCaseTest {
    private final FinanceEntryPort entries = mock(FinanceEntryPort.class);
    private final MarketplaceSettlementPort settlements = mock(MarketplaceSettlementPort.class);
    private final SalesChannelPort channels = mock(SalesChannelPort.class);
    private final MarketplaceOrderPort orders = mock(MarketplaceOrderPort.class);
    private final FinanceUseCase useCase = new FinanceUseCase(entries, settlements, channels, orders);

    @BeforeEach
    void setUp() {
        when(entries.save(any(FinanceEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(settlements.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsAndListsEntriesAndCalculatesProfitLoss() {
        LocalDate from = LocalDate.of(2025, 1, 1);
        LocalDate to = from.plusDays(2);
        UUID orderId = UUID.randomUUID();
        MarketplaceOrder order = mock(MarketplaceOrder.class);
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        FinanceEntry income = new FinanceEntry(FinanceEntryType.INCOME, FinanceEntryCategory.SALE,
                "Sale", BigDecimal.TEN, "BRL", null, Instant.parse("2025-01-01T10:00:00Z"));
        FinanceEntry expense = new FinanceEntry(FinanceEntryType.EXPENSE, FinanceEntryCategory.PACKAGING,
                "Box", BigDecimal.valueOf(3), "BRL", null, Instant.parse("2025-01-02T10:00:00Z"));
        FinanceEntry foreignIncome = new FinanceEntry(FinanceEntryType.INCOME, FinanceEntryCategory.SALE,
                "Sale", BigDecimal.valueOf(4), "USD", null, Instant.parse("2025-01-02T10:00:00Z"));
        when(entries.findByOccurredAtGreaterThanEqualAndOccurredAtLessThan(any(), any()))
                .thenReturn(List.of(income, expense, foreignIncome));

        assertThat(useCase.createEntry(FinanceEntryType.INCOME, FinanceEntryCategory.SALE,
                "Sale", BigDecimal.TEN, null, null, Instant.now()).currency()).isEqualTo("BRL");
        assertThat(useCase.createEntry(FinanceEntryType.INCOME, FinanceEntryCategory.SALE,
                "Order sale", BigDecimal.TEN, null, orderId, Instant.now()).description()).isEqualTo("Order sale");
        assertThat(useCase.listEntries(from, to)).hasSize(3);
        assertThat(useCase.profitLoss(from, to))
                .extracting("currency")
                .containsExactly("BRL", "USD");
    }

    @Test
    void createsSettlementsAndRejectsMissingRelatedRecordsOrInvalidRanges() {
        UUID channelId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        SalesChannel channel = mock(SalesChannel.class);
        MarketplaceOrder order = mock(MarketplaceOrder.class);
        when(channels.findById(channelId)).thenReturn(Optional.of(channel));
        when(orders.findById(orderId)).thenReturn(Optional.of(order));
        when(settlements.findAllByOrderByCreatedAtDesc()).thenReturn(List.of());

        assertThat(useCase.createSettlement(channelId, "settlement", BigDecimal.TEN,
                BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, Instant.now(), null, List.of(orderId)))
                .isNotNull();
        assertThat(useCase.listSettlements()).isEmpty();

        when(channels.findById(channelId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.createSettlement(channelId, "missing", BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null, null, List.of()))
                .isInstanceOf(EntityNotFoundException.class);
        when(channels.findById(channelId)).thenReturn(Optional.of(channel));
        when(orders.findById(orderId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.createEntry(FinanceEntryType.INCOME, FinanceEntryCategory.SALE,
                "Missing order", BigDecimal.ONE, null, orderId, Instant.now()))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> useCase.createSettlement(channelId, "missing-order", BigDecimal.ONE,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, null, null, List.of(orderId)))
                .isInstanceOf(EntityNotFoundException.class);

        assertThatThrownBy(() -> useCase.listEntries(null, LocalDate.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.FINANCE_DATE_RANGE_INVALID);
        assertThatThrownBy(() -> useCase.listEntries(LocalDate.now(), LocalDate.now().minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.FINANCE_DATE_RANGE_INVALID);
    }
}
