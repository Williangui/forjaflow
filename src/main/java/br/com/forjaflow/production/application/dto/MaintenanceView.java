package br.com.forjaflow.production.application.dto;

import br.com.forjaflow.production.domain.MaintenanceTask;
import br.com.forjaflow.production.domain.MaintenanceTaskStatus;

import java.time.Instant;
import java.util.UUID;

public record MaintenanceView(UUID id, UUID printerId, String title, Instant dueAt,
                              MaintenanceTaskStatus status, Instant completedAt) {
    public static MaintenanceView from(MaintenanceTask task) {
        return new MaintenanceView(task.getId(), task.getPrinterId(), task.getTitle(),
                task.getDueAt(), task.getStatus(), task.getCompletedAt());
    }
}
