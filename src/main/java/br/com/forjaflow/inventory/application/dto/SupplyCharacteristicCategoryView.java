package br.com.forjaflow.inventory.application.dto;

import br.com.forjaflow.inventory.domain.SupplyCharacteristicCategory;
import java.util.List;
import java.util.UUID;

public record SupplyCharacteristicCategoryView(UUID id, String name, List<SupplyCharacteristicValueView> values) {
    public static SupplyCharacteristicCategoryView from(SupplyCharacteristicCategory category) {
        return new SupplyCharacteristicCategoryView(category.getId(), category.getName(),
                category.getValues().stream().map(SupplyCharacteristicValueView::from).toList());
    }
}

