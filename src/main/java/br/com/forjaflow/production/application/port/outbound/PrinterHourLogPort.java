package br.com.forjaflow.production.application.port.outbound;

import br.com.forjaflow.production.domain.PrinterHourLog;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.UUID;

public interface PrinterHourLogPort extends CrudRepositoryPort<PrinterHourLog, UUID> {
}
