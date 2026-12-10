package br.com.forjaflow.production.application.port.outbound;

import br.com.forjaflow.production.domain.ProductionOrderEvent;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.UUID;

public interface ProductionOrderEventPort extends CrudRepositoryPort<ProductionOrderEvent, UUID> {
}
