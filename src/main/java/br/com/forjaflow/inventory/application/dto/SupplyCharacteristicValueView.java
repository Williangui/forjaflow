package br.com.forjaflow.inventory.application.dto;

import br.com.forjaflow.inventory.domain.SupplyCharacteristicValue;
import java.util.UUID;

public record SupplyCharacteristicValueView(UUID id, String value) {
    public static SupplyCharacteristicValueView from(SupplyCharacteristicValue characteristicValue) {
        return new SupplyCharacteristicValueView(characteristicValue.getId(), characteristicValue.getValue());
    }
}

