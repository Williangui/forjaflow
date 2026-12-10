package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MaintenanceTaskTest {
    @Test
    void completesPendingMaintenanceAndExposesPrinterId() {
        Printer printer = mock(Printer.class);
        UUID printerId = UUID.randomUUID();
        when(printer.getId()).thenReturn(printerId);
        Instant dueAt = Instant.parse("2026-12-10T12:00:00Z");
        MaintenanceTask task = new MaintenanceTask(printer, "  Clean nozzle  ", "Routine", 500L, dueAt);

        assertThat(task.getTitle()).isEqualTo("Clean nozzle");
        assertThat(task.getPrinterId()).isEqualTo(printerId);
        assertThat(task.getStatus()).isEqualTo(MaintenanceTaskStatus.PENDING);
        assertThat(task.getDueAt()).isEqualTo(dueAt);

        task.complete();

        assertThat(task.getStatus()).isEqualTo(MaintenanceTaskStatus.COMPLETED);
        assertThat(task.getCompletedAt()).isNotNull();
        assertThatThrownBy(task::complete)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.MAINTENANCE_MUST_BE_PENDING);
    }

    @Test
    void rejectsMissingTitleAndNonPositiveIntervals() {
        assertThatThrownBy(() -> new MaintenanceTask(mock(Printer.class), " ", null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.MAINTENANCE_TITLE_REQUIRED);
        assertThatThrownBy(() -> new MaintenanceTask(mock(Printer.class), "Clean", null, 0L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(ErrorMessages.INTERVAL_MUST_BE_POSITIVE);
    }
}
