package br.com.forjaflow.production.adapter.outbound.persistence;

import br.com.forjaflow.production.application.port.outbound.MaintenanceTaskPort;
import br.com.forjaflow.production.domain.MaintenanceTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MaintenanceTaskRepository extends JpaRepository<MaintenanceTask, UUID>, MaintenanceTaskPort {
    List<MaintenanceTask> findByPrinterIdOrderByDueAtAsc(UUID printerId);
}
