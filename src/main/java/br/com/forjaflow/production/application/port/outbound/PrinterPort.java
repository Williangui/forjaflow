package br.com.forjaflow.production.application.port.outbound;

import br.com.forjaflow.production.domain.Printer;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.UUID;

public interface PrinterPort extends CrudRepositoryPort<Printer, UUID> {
}
