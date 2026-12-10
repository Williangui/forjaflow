package br.com.forjaflow.production.application.port.outbound;

import br.com.forjaflow.production.domain.ProductionScrap;
import br.com.forjaflow.shared.application.port.outbound.CrudRepositoryPort;

import java.util.UUID;

public interface ProductionScrapPort extends CrudRepositoryPort<ProductionScrap, UUID> {
}
