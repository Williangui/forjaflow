package br.com.forjaflow.production.adapter.outbound.persistence;

import br.com.forjaflow.production.application.port.outbound.ProductionOrderEventPort;
import br.com.forjaflow.production.domain.ProductionOrderEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProductionOrderEventRepository extends JpaRepository<ProductionOrderEvent, UUID>, ProductionOrderEventPort {
}
