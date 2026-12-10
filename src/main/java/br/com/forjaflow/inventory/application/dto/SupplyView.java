package br.com.forjaflow.inventory.application.dto;

import br.com.forjaflow.inventory.domain.SecondarySupply;

import java.math.BigDecimal;
import java.util.UUID;

public record SupplyView(UUID id, String sku, String name, String unit, BigDecimal quantity,
                         BigDecimal minimumQuantity, BigDecimal unitCost) {
    public static SupplyView from(SecondarySupply supply) {
        return new SupplyView(supply.getId(), supply.getSku(), supply.getName(), supply.getUnit(),
                supply.getQuantity(), supply.getMinimumQuantity(), supply.getUnitCost());
    }
}
