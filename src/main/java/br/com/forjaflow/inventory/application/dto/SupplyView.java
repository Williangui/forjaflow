package br.com.forjaflow.inventory.application.dto;

import br.com.forjaflow.inventory.domain.SecondarySupply;

import java.math.BigDecimal;
import java.util.UUID;

public record SupplyView(UUID id, String sku, String name, String unit, BigDecimal quantity,
                         BigDecimal minimumQuantity, BigDecimal unitCost, UUID characteristicCategoryId,
                         String characteristicCategory, UUID characteristicValueId, String characteristicValue) {
    public static SupplyView from(SecondarySupply supply) {
        var value = supply.getCharacteristicValue();
        var category = value == null ? null : value.getCategory();
        return new SupplyView(supply.getId(), supply.getSku(), supply.getName(), supply.getUnit(),
                supply.getQuantity(), supply.getMinimumQuantity(), supply.getUnitCost(),
                category == null ? null : category.getId(), category == null ? null : category.getName(),
                value == null ? null : value.getId(), value == null ? null : value.getValue());
    }
}
