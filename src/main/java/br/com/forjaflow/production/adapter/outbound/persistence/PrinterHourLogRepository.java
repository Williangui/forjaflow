package br.com.forjaflow.production.adapter.outbound.persistence;

import br.com.forjaflow.production.application.port.outbound.PrinterHourLogPort;
import br.com.forjaflow.production.domain.PrinterHourLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PrinterHourLogRepository extends JpaRepository<PrinterHourLog, UUID>, PrinterHourLogPort {
}
