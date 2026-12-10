package br.com.forjaflow.finance.adapter.inbound.web;

import br.com.forjaflow.finance.application.FinanceUseCase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FinanceControllerTest {
    private final FinanceUseCase finance = mock(FinanceUseCase.class);
    private final FinanceController controller = new FinanceController(finance);

    @Test
    void listsEntriesForDateRange() {
        LocalDate from = LocalDate.of(2025, 1, 1);
        LocalDate to = from.plusDays(1);
        when(finance.listEntries(from, to)).thenReturn(List.of());

        controller.listEntries(from, to);

        verify(finance).listEntries(from, to);
    }
}
