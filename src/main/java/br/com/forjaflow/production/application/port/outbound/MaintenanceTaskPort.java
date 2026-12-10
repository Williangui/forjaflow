package br.com.forjaflow.production.application.port.outbound;

import br.com.forjaflow.production.domain.MaintenanceTask;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.List;
import java.util.UUID;

public interface MaintenanceTaskPort extends CrudRepositoryPort<MaintenanceTask, UUID> {
    List<MaintenanceTask> findByPrinterIdOrderByDueAtAsc(UUID printerId);
}
