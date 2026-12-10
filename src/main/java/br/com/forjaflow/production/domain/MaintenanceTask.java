package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "maintenance_tasks")
@Getter
public class MaintenanceTask extends CreatedEntity {
    @Getter(AccessLevel.NONE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printer_id", nullable = false) private Printer printer;
    @Column(nullable = false, length = 160) private String title;
    @Column(length = 500) private String description;
    @Column(name = "interval_print_minutes") private Long intervalPrintMinutes;
    @Column(name = "due_at") private Instant dueAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private MaintenanceTaskStatus status;
    @Column(name = "completed_at") private Instant completedAt;

    protected MaintenanceTask() {
    }

    public MaintenanceTask(Printer printer, String title, String description, Long intervalPrintMinutes, Instant dueAt) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException(ErrorMessages.MAINTENANCE_TITLE_REQUIRED);
        if (intervalPrintMinutes != null && intervalPrintMinutes <= 0) throw new IllegalArgumentException(ErrorMessages.INTERVAL_MUST_BE_POSITIVE);
        this.printer = printer;
        this.title = title.trim();
        this.description = description;
        this.intervalPrintMinutes = intervalPrintMinutes;
        this.dueAt = dueAt;
        this.status = MaintenanceTaskStatus.PENDING;
    }

    public void complete() {
        if (status != MaintenanceTaskStatus.PENDING) throw new IllegalArgumentException(ErrorMessages.MAINTENANCE_MUST_BE_PENDING);
        status = MaintenanceTaskStatus.COMPLETED;
        completedAt = Instant.now();
    }

    public UUID getPrinterId() { return printer.getId(); }
}
