package br.com.forjaflow.production.domain;

import br.com.forjaflow.shared.i18n.ErrorMessages;
import br.com.forjaflow.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "printer_hour_logs")
public class PrinterHourLog extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "printer_id", nullable = false) private Printer printer;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_order_id") private ProductionOrder productionOrder;
    @Column(name = "print_minutes", nullable = false) private int printMinutes;
    @Column(length = 500) private String note;
    @Column(name = "recorded_at", nullable = false, updatable = false) private Instant recordedAt;

    protected PrinterHourLog() {
    }

    public PrinterHourLog(Printer printer, ProductionOrder productionOrder, int printMinutes, String note) {
        if (printMinutes <= 0) throw new IllegalArgumentException(ErrorMessages.PRINT_MINUTES_MUST_BE_POSITIVE);
        this.printer = printer;
        this.productionOrder = productionOrder;
        this.printMinutes = printMinutes;
        this.note = note;
    }

    @PrePersist void onCreate() { recordedAt = Instant.now(); }
}
